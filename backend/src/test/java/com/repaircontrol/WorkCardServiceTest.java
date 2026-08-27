package com.repaircontrol;

import com.repaircontrol.api.dto.TransitionRequest;
import com.repaircontrol.api.dto.UpdateWorkCardRequest;
import com.repaircontrol.config.FileStorageProperties;
import com.repaircontrol.domain.CardComment;
import com.repaircontrol.domain.MediaAttachment;
import com.repaircontrol.domain.ObjectMember;
import com.repaircontrol.domain.ObjectRole;
import com.repaircontrol.domain.RepairObject;
import com.repaircontrol.domain.StatusEvent;
import com.repaircontrol.domain.UserAccount;
import com.repaircontrol.domain.WorkCard;
import com.repaircontrol.domain.WorkCardStatus;
import com.repaircontrol.domain.WorkSubmission;
import com.repaircontrol.error.ApiException;
import com.repaircontrol.repo.CardCommentRepository;
import com.repaircontrol.repo.MediaAttachmentRepository;
import com.repaircontrol.repo.StatusEventRepository;
import com.repaircontrol.repo.UserAccountRepository;
import com.repaircontrol.repo.WorkCardRepository;
import com.repaircontrol.repo.WorkSubmissionRepository;
import com.repaircontrol.service.AccessService;
import com.repaircontrol.service.FileStorageService;
import com.repaircontrol.service.WorkCardService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class WorkCardServiceTest {

    private static final Long WORK_CARD_ID = 1L;
    private static final Long OBJECT_ID = 100L;
    private static final Long EXECUTOR_ID = 10L;
    private static final Long CUSTOMER_ID = 20L;
    private static final Long OTHER_USER_ID = 30L;

    @Mock
    private WorkCardRepository workCards;
    @Mock
    private WorkSubmissionRepository submissions;
    @Mock
    private MediaAttachmentRepository media;
    @Mock
    private CardCommentRepository comments;
    @Mock
    private StatusEventRepository statusEvents;
    @Mock
    private UserAccountRepository users;
    @Mock
    private AccessService accessService;
    @Mock
    private FileStorageService files;
    @Mock
    private FileStorageProperties fileProperties;

    @InjectMocks
    private WorkCardService workCardService;

    @Test
    void plannedToInProgressRecordsHistoryWhenActorIsAssignee() {
        UserAccount executor = user(EXECUTOR_ID);
        WorkCard card = workCard(WorkCardStatus.PLANNED, executor);

        givenTransitionActor(EXECUTOR_ID, executor, ObjectRole.EXECUTOR, card);

        workCardService.transition(EXECUTOR_ID, WORK_CARD_ID, transition(WorkCardStatus.IN_PROGRESS));

        assertThat(card.getStatus()).isEqualTo(WorkCardStatus.IN_PROGRESS);
        assertLastHistory(WorkCardStatus.PLANNED, WorkCardStatus.IN_PROGRESS, executor, null);
    }

    @Test
    void plannedToInProgressRejectsNonAssigneeWith403() {
        UserAccount executor = user(EXECUTOR_ID);
        UserAccount otherUser = user(OTHER_USER_ID);
        WorkCard card = workCard(WorkCardStatus.PLANNED, executor);

        givenTransitionActor(OTHER_USER_ID, otherUser, ObjectRole.EXECUTOR, card);

        ApiException ex = assertThrows(
                ApiException.class,
                () -> workCardService.transition(OTHER_USER_ID, WORK_CARD_ID, transition(WorkCardStatus.IN_PROGRESS))
        );

        assertApiError(ex, HttpStatus.FORBIDDEN, "FORBIDDEN");
        assertThat(card.getStatus()).isEqualTo(WorkCardStatus.PLANNED);
        verify(statusEvents, never()).save(any(StatusEvent.class));
    }

    @Test
    void plannedToInProgressRejectsWrongCurrentStatusWith409() {
        UserAccount executor = user(EXECUTOR_ID);
        WorkCard card = workCard(WorkCardStatus.ON_REVIEW, executor);

        givenTransitionActor(EXECUTOR_ID, executor, ObjectRole.EXECUTOR, card);

        ApiException ex = assertThrows(
                ApiException.class,
                () -> workCardService.transition(EXECUTOR_ID, WORK_CARD_ID, transition(WorkCardStatus.IN_PROGRESS))
        );

        assertApiError(ex, HttpStatus.CONFLICT, "INVALID_STATUS_TRANSITION");
        assertThat(card.getStatus()).isEqualTo(WorkCardStatus.ON_REVIEW);
        verify(statusEvents, never()).save(any(StatusEvent.class));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 5, 10})
    void submitForReviewCreatesSubmissionAttachmentsAndHistoryForOneToTenPhotos(int photoCount) {
        UserAccount executor = user(EXECUTOR_ID);
        WorkCard card = workCard(WorkCardStatus.IN_PROGRESS, executor);
        List<MultipartFile> photos = photos(photoCount);

        givenCardAccess(EXECUTOR_ID, card);
        given(users.findById(EXECUTOR_ID)).willReturn(Optional.of(executor));
        givenPhotoLimits();
        givenStoredPhotos();

        workCardService.submit(EXECUTOR_ID, WORK_CARD_ID, photos, null);

        assertThat(card.getStatus()).isEqualTo(WorkCardStatus.ON_REVIEW);

        ArgumentCaptor<WorkSubmission> submissionCaptor = ArgumentCaptor.forClass(WorkSubmission.class);
        verify(submissions).save(submissionCaptor.capture());
        WorkSubmission submission = submissionCaptor.getValue();
        assertThat(submission.getWorkCard()).isSameAs(card);
        assertThat(submission.getSubmittedBy()).isSameAs(executor);

        ArgumentCaptor<MediaAttachment> attachmentCaptor = ArgumentCaptor.forClass(MediaAttachment.class);
        verify(media, times(photoCount)).save(attachmentCaptor.capture());
        assertThat(attachmentCaptor.getAllValues())
                .allSatisfy(attachment -> assertThat(attachment.getSubmission()).isSameAs(submission))
                .extracting(MediaAttachment::getFileName, MediaAttachment::getMimeType, MediaAttachment::getFileSize)
                .containsExactlyElementsOf(
                        IntStream.rangeClosed(1, photoCount)
                                .mapToObj(index -> tuple("photo-" + index + ".jpg", "image/jpeg", 1024L))
                                .toList()
                );
        assertLastHistory(WorkCardStatus.IN_PROGRESS, WorkCardStatus.ON_REVIEW, executor, null);
    }

    @Test
    void submitForReviewRejectsMissingPhotosWith400() {
        UserAccount executor = user(EXECUTOR_ID);
        WorkCard card = workCard(WorkCardStatus.IN_PROGRESS, executor);

        givenCardAccess(EXECUTOR_ID, card);
        givenMinimumPhotoCount();

        ApiException ex = assertThrows(
                ApiException.class,
                () -> workCardService.submit(EXECUTOR_ID, WORK_CARD_ID, null, null)
        );

        assertApiError(ex, HttpStatus.BAD_REQUEST, "VALIDATION_ERROR");
        assertThat(card.getStatus()).isEqualTo(WorkCardStatus.IN_PROGRESS);
        verify(submissions, never()).save(any(WorkSubmission.class));
        verify(media, never()).save(any(MediaAttachment.class));
        verify(statusEvents, never()).save(any(StatusEvent.class));
    }

    @Test
    void submitForReviewRejectsOnlyEmptyPhotosWith400() {
        UserAccount executor = user(EXECUTOR_ID);
        WorkCard card = workCard(WorkCardStatus.IN_PROGRESS, executor);

        givenCardAccess(EXECUTOR_ID, card);
        givenMinimumPhotoCount();

        ApiException ex = assertThrows(
                ApiException.class,
                () -> workCardService.submit(EXECUTOR_ID, WORK_CARD_ID, List.of(emptyPhoto()), null)
        );

        assertApiError(ex, HttpStatus.BAD_REQUEST, "VALIDATION_ERROR");
        assertThat(card.getStatus()).isEqualTo(WorkCardStatus.IN_PROGRESS);
        verify(submissions, never()).save(any(WorkSubmission.class));
        verify(media, never()).save(any(MediaAttachment.class));
        verify(statusEvents, never()).save(any(StatusEvent.class));
    }

    @Test
    void submitForReviewRejectsElevenPhotosWith400BeforeStorage() {
        UserAccount executor = user(EXECUTOR_ID);
        WorkCard card = workCard(WorkCardStatus.IN_PROGRESS, executor);

        givenCardAccess(EXECUTOR_ID, card);
        givenPhotoLimits();

        ApiException ex = assertThrows(
                ApiException.class,
                () -> workCardService.submit(EXECUTOR_ID, WORK_CARD_ID, photos(11), null)
        );

        assertApiError(ex, HttpStatus.BAD_REQUEST, "VALIDATION_ERROR");
        assertThat(card.getStatus()).isEqualTo(WorkCardStatus.IN_PROGRESS);
        verify(files, never()).storePhoto(any(MultipartFile.class));
        verify(submissions, never()).save(any(WorkSubmission.class));
        verify(statusEvents, never()).save(any(StatusEvent.class));
    }

    @Test
    void submitForReviewMapsInvalidPhotoFormatTo400() {
        UserAccount executor = user(EXECUTOR_ID);
        WorkCard card = workCard(WorkCardStatus.IN_PROGRESS, executor);
        MultipartFile invalidPhoto = new MockMultipartFile("files", "result.txt", "text/plain", "plain text".getBytes());

        givenCardAccess(EXECUTOR_ID, card);
        given(users.findById(EXECUTOR_ID)).willReturn(Optional.of(executor));
        givenPhotoLimits();
        given(files.storePhoto(any(MultipartFile.class))).willThrow(new ApiException(
                "UNSUPPORTED_MEDIA_TYPE",
                "Допустимы только JPG, PNG, WebP",
                HttpStatus.UNSUPPORTED_MEDIA_TYPE
        ));

        ApiException ex = assertThrows(
                ApiException.class,
                () -> workCardService.submit(EXECUTOR_ID, WORK_CARD_ID, List.of(invalidPhoto), null)
        );

        assertApiError(ex, HttpStatus.BAD_REQUEST, "VALIDATION_ERROR");
        assertThat(card.getStatus()).isEqualTo(WorkCardStatus.IN_PROGRESS);
        verify(media, never()).save(any(MediaAttachment.class));
        verify(statusEvents, never()).save(any(StatusEvent.class));
    }

    @Test
    void submitForReviewRejectsNonAssigneeWith403() {
        UserAccount executor = user(EXECUTOR_ID);
        WorkCard card = workCard(WorkCardStatus.IN_PROGRESS, executor);

        givenCardAccess(OTHER_USER_ID, card);

        ApiException ex = assertThrows(
                ApiException.class,
                () -> workCardService.submit(OTHER_USER_ID, WORK_CARD_ID, List.of(photo("photo.jpg")), null)
        );

        assertApiError(ex, HttpStatus.FORBIDDEN, "FORBIDDEN");
        assertThat(card.getStatus()).isEqualTo(WorkCardStatus.IN_PROGRESS);
        verify(statusEvents, never()).save(any(StatusEvent.class));
    }

    @Test
    void submitForReviewRejectsWrongCurrentStatusWith409() {
        UserAccount executor = user(EXECUTOR_ID);
        WorkCard card = workCard(WorkCardStatus.PLANNED, executor);

        givenCardAccess(EXECUTOR_ID, card);

        ApiException ex = assertThrows(
                ApiException.class,
                () -> workCardService.submit(EXECUTOR_ID, WORK_CARD_ID, List.of(photo("photo.jpg")), null)
        );

        assertApiError(ex, HttpStatus.CONFLICT, "INVALID_STATUS_TRANSITION");
        assertThat(card.getStatus()).isEqualTo(WorkCardStatus.PLANNED);
        verify(statusEvents, never()).save(any(StatusEvent.class));
    }

    @Test
    void onReviewToAwaitingPaymentRecordsHistoryWhenActorIsCustomer() {
        UserAccount executor = user(EXECUTOR_ID);
        UserAccount customer = user(CUSTOMER_ID);
        WorkCard card = workCard(WorkCardStatus.ON_REVIEW, executor);

        givenTransitionActor(CUSTOMER_ID, customer, ObjectRole.CUSTOMER, card);

        workCardService.transition(CUSTOMER_ID, WORK_CARD_ID, transition(WorkCardStatus.AWAITING_PAYMENT));

        assertThat(card.getStatus()).isEqualTo(WorkCardStatus.AWAITING_PAYMENT);
        assertLastHistory(WorkCardStatus.ON_REVIEW, WorkCardStatus.AWAITING_PAYMENT, customer, null);
    }

    @Test
    void onReviewToAwaitingPaymentRejectsNonCustomerWith403() {
        UserAccount executor = user(EXECUTOR_ID);
        WorkCard card = workCard(WorkCardStatus.ON_REVIEW, executor);

        givenTransitionActor(EXECUTOR_ID, executor, ObjectRole.EXECUTOR, card);

        ApiException ex = assertThrows(
                ApiException.class,
                () -> workCardService.transition(EXECUTOR_ID, WORK_CARD_ID, transition(WorkCardStatus.AWAITING_PAYMENT))
        );

        assertApiError(ex, HttpStatus.FORBIDDEN, "FORBIDDEN");
        assertThat(card.getStatus()).isEqualTo(WorkCardStatus.ON_REVIEW);
        verify(statusEvents, never()).save(any(StatusEvent.class));
    }

    @Test
    void onReviewToAwaitingPaymentRejectsWrongCurrentStatusWith409() {
        UserAccount executor = user(EXECUTOR_ID);
        UserAccount customer = user(CUSTOMER_ID);
        WorkCard card = workCard(WorkCardStatus.PLANNED, executor);

        givenTransitionActor(CUSTOMER_ID, customer, ObjectRole.CUSTOMER, card);

        ApiException ex = assertThrows(
                ApiException.class,
                () -> workCardService.transition(CUSTOMER_ID, WORK_CARD_ID, transition(WorkCardStatus.AWAITING_PAYMENT))
        );

        assertApiError(ex, HttpStatus.CONFLICT, "INVALID_STATUS_TRANSITION");
        assertThat(card.getStatus()).isEqualTo(WorkCardStatus.PLANNED);
        verify(statusEvents, never()).save(any(StatusEvent.class));
    }

    @Test
    void awaitingPaymentToPaidRecordsHistoryWhenActorIsCustomer() {
        UserAccount executor = user(EXECUTOR_ID);
        UserAccount customer = user(CUSTOMER_ID);
        WorkCard card = workCard(WorkCardStatus.AWAITING_PAYMENT, executor);

        givenTransitionActor(CUSTOMER_ID, customer, ObjectRole.CUSTOMER, card);

        workCardService.transition(CUSTOMER_ID, WORK_CARD_ID, transition(WorkCardStatus.PAID));

        assertThat(card.getStatus()).isEqualTo(WorkCardStatus.PAID);
        assertLastHistory(WorkCardStatus.AWAITING_PAYMENT, WorkCardStatus.PAID, customer, null);
    }

    @Test
    void awaitingPaymentToPaidRejectsNonCustomerWith403() {
        UserAccount executor = user(EXECUTOR_ID);
        WorkCard card = workCard(WorkCardStatus.AWAITING_PAYMENT, executor);

        givenTransitionActor(EXECUTOR_ID, executor, ObjectRole.EXECUTOR, card);

        ApiException ex = assertThrows(
                ApiException.class,
                () -> workCardService.transition(EXECUTOR_ID, WORK_CARD_ID, transition(WorkCardStatus.PAID))
        );

        assertApiError(ex, HttpStatus.FORBIDDEN, "FORBIDDEN");
        assertThat(card.getStatus()).isEqualTo(WorkCardStatus.AWAITING_PAYMENT);
        verify(statusEvents, never()).save(any(StatusEvent.class));
    }

    @Test
    void awaitingPaymentToPaidRejectsWrongCurrentStatusWith409() {
        UserAccount executor = user(EXECUTOR_ID);
        UserAccount customer = user(CUSTOMER_ID);
        WorkCard card = workCard(WorkCardStatus.ON_REVIEW, executor);

        givenTransitionActor(CUSTOMER_ID, customer, ObjectRole.CUSTOMER, card);

        ApiException ex = assertThrows(
                ApiException.class,
                () -> workCardService.transition(CUSTOMER_ID, WORK_CARD_ID, transition(WorkCardStatus.PAID))
        );

        assertApiError(ex, HttpStatus.CONFLICT, "INVALID_STATUS_TRANSITION");
        assertThat(card.getStatus()).isEqualTo(WorkCardStatus.ON_REVIEW);
        verify(statusEvents, never()).save(any(StatusEvent.class));
    }

    @Test
    void onReviewToReworkStoresCommentAndHistoryWhenActorIsCustomer() {
        UserAccount executor = user(EXECUTOR_ID);
        UserAccount customer = user(CUSTOMER_ID);
        WorkCard card = workCard(WorkCardStatus.ON_REVIEW, executor);

        givenTransitionActor(CUSTOMER_ID, customer, ObjectRole.CUSTOMER, card);

        workCardService.transition(CUSTOMER_ID, WORK_CARD_ID, new TransitionRequest(WorkCardStatus.REWORK, "Fix paint line"));

        assertThat(card.getStatus()).isEqualTo(WorkCardStatus.REWORK);

        ArgumentCaptor<CardComment> commentCaptor = ArgumentCaptor.forClass(CardComment.class);
        verify(comments).save(commentCaptor.capture());
        assertThat(commentCaptor.getValue().getWorkCard()).isSameAs(card);
        assertThat(commentCaptor.getValue().getAuthor()).isSameAs(customer);
        assertThat(commentCaptor.getValue().getContent()).isEqualTo("Fix paint line");

        assertLastHistory(WorkCardStatus.ON_REVIEW, WorkCardStatus.REWORK, customer, "Fix paint line");
    }

    @Test
    void onReviewToReworkRejectsNonCustomerWith403() {
        UserAccount executor = user(EXECUTOR_ID);
        WorkCard card = workCard(WorkCardStatus.ON_REVIEW, executor);

        givenTransitionActor(EXECUTOR_ID, executor, ObjectRole.EXECUTOR, card);

        ApiException ex = assertThrows(
                ApiException.class,
                () -> workCardService.transition(EXECUTOR_ID, WORK_CARD_ID, new TransitionRequest(WorkCardStatus.REWORK, "Fix it"))
        );

        assertApiError(ex, HttpStatus.FORBIDDEN, "FORBIDDEN");
        assertThat(card.getStatus()).isEqualTo(WorkCardStatus.ON_REVIEW);
        verify(comments, never()).save(any(CardComment.class));
        verify(statusEvents, never()).save(any(StatusEvent.class));
    }

    @Test
    void onReviewToReworkRejectsWrongCurrentStatusWith409() {
        UserAccount executor = user(EXECUTOR_ID);
        UserAccount customer = user(CUSTOMER_ID);
        WorkCard card = workCard(WorkCardStatus.PLANNED, executor);

        givenTransitionActor(CUSTOMER_ID, customer, ObjectRole.CUSTOMER, card);

        ApiException ex = assertThrows(
                ApiException.class,
                () -> workCardService.transition(CUSTOMER_ID, WORK_CARD_ID, new TransitionRequest(WorkCardStatus.REWORK, "Fix it"))
        );

        assertApiError(ex, HttpStatus.CONFLICT, "INVALID_STATUS_TRANSITION");
        assertThat(card.getStatus()).isEqualTo(WorkCardStatus.PLANNED);
        verify(comments, never()).save(any(CardComment.class));
        verify(statusEvents, never()).save(any(StatusEvent.class));
    }

    @Test
    void onReviewToReworkRejectsBlankCommentWith400() {
        UserAccount executor = user(EXECUTOR_ID);
        UserAccount customer = user(CUSTOMER_ID);
        WorkCard card = workCard(WorkCardStatus.ON_REVIEW, executor);

        givenTransitionActor(CUSTOMER_ID, customer, ObjectRole.CUSTOMER, card);

        ApiException ex = assertThrows(
                ApiException.class,
                () -> workCardService.transition(CUSTOMER_ID, WORK_CARD_ID, new TransitionRequest(WorkCardStatus.REWORK, "   "))
        );

        assertApiError(ex, HttpStatus.BAD_REQUEST, "VALIDATION_ERROR");
        assertThat(card.getStatus()).isEqualTo(WorkCardStatus.ON_REVIEW);
        verify(comments, never()).save(any(CardComment.class));
        verify(statusEvents, never()).save(any(StatusEvent.class));
    }

    @Test
    void reworkToInProgressRecordsHistoryWhenActorIsAssignee() {
        UserAccount executor = user(EXECUTOR_ID);
        WorkCard card = workCard(WorkCardStatus.REWORK, executor);

        givenTransitionActor(EXECUTOR_ID, executor, ObjectRole.EXECUTOR, card);

        workCardService.transition(EXECUTOR_ID, WORK_CARD_ID, transition(WorkCardStatus.IN_PROGRESS));

        assertThat(card.getStatus()).isEqualTo(WorkCardStatus.IN_PROGRESS);
        assertLastHistory(WorkCardStatus.REWORK, WorkCardStatus.IN_PROGRESS, executor, null);
    }

    @Test
    void reworkToInProgressRejectsNonAssigneeWith403() {
        UserAccount executor = user(EXECUTOR_ID);
        UserAccount otherUser = user(OTHER_USER_ID);
        WorkCard card = workCard(WorkCardStatus.REWORK, executor);

        givenTransitionActor(OTHER_USER_ID, otherUser, ObjectRole.EXECUTOR, card);

        ApiException ex = assertThrows(
                ApiException.class,
                () -> workCardService.transition(OTHER_USER_ID, WORK_CARD_ID, transition(WorkCardStatus.IN_PROGRESS))
        );

        assertApiError(ex, HttpStatus.FORBIDDEN, "FORBIDDEN");
        assertThat(card.getStatus()).isEqualTo(WorkCardStatus.REWORK);
        verify(statusEvents, never()).save(any(StatusEvent.class));
    }

    @Test
    void reworkToInProgressRejectsWrongCurrentStatusWith409() {
        UserAccount executor = user(EXECUTOR_ID);
        WorkCard card = workCard(WorkCardStatus.ON_REVIEW, executor);

        givenTransitionActor(EXECUTOR_ID, executor, ObjectRole.EXECUTOR, card);

        ApiException ex = assertThrows(
                ApiException.class,
                () -> workCardService.transition(EXECUTOR_ID, WORK_CARD_ID, transition(WorkCardStatus.IN_PROGRESS))
        );

        assertApiError(ex, HttpStatus.CONFLICT, "INVALID_STATUS_TRANSITION");
        assertThat(card.getStatus()).isEqualTo(WorkCardStatus.ON_REVIEW);
        verify(statusEvents, never()).save(any(StatusEvent.class));
    }

    @Test
    void paidRejectsFurtherTransitionsWith409() {
        UserAccount executor = user(EXECUTOR_ID);
        WorkCard card = workCard(WorkCardStatus.PAID, executor);

        givenTransitionActor(EXECUTOR_ID, executor, ObjectRole.EXECUTOR, card);

        ApiException ex = assertThrows(
                ApiException.class,
                () -> workCardService.transition(EXECUTOR_ID, WORK_CARD_ID, transition(WorkCardStatus.IN_PROGRESS))
        );

        assertApiError(ex, HttpStatus.CONFLICT, "INVALID_STATUS_TRANSITION");
        assertThat(card.getStatus()).isEqualTo(WorkCardStatus.PAID);
        verify(statusEvents, never()).save(any(StatusEvent.class));
    }

    @Test
    void updateRejectsBusinessFieldsOutsidePlanned() {
        UserAccount executor = user(EXECUTOR_ID);
        WorkCard card = workCard(WorkCardStatus.IN_PROGRESS, executor);

        givenCardAccess(EXECUTOR_ID, card);

        ApiException ex = assertThrows(
                ApiException.class,
                () -> workCardService.update(EXECUTOR_ID, WORK_CARD_ID, updateRequest())
        );

        assertApiError(ex, HttpStatus.CONFLICT, "CONFLICT");
        assertThat(card.getTitle()).isEqualTo("Original title");
        assertThat(card.getDescription()).isEqualTo("Original description");
        assertThat(card.getPrice()).isEqualByComparingTo("1000.00");
        assertThat(card.getDeadline()).isEqualTo(LocalDate.of(2026, 9, 15));
    }

    @Test
    void updateAllowsBusinessFieldsWhilePlanned() {
        UserAccount executor = user(EXECUTOR_ID);
        WorkCard card = workCard(WorkCardStatus.PLANNED, executor);

        givenCardAccess(EXECUTOR_ID, card);

        workCardService.update(EXECUTOR_ID, WORK_CARD_ID, updateRequest());

        assertThat(card.getTitle()).isEqualTo("Updated title");
        assertThat(card.getDescription()).isEqualTo("Updated description");
        assertThat(card.getPrice()).isEqualByComparingTo("1250.00");
        assertThat(card.getDeadline()).isEqualTo(LocalDate.of(2026, 9, 20));
    }

    @Test
    void fullCycleWithOneReworkCanReturnToReviewThenBePaid() {
        UserAccount executor = user(EXECUTOR_ID);
        UserAccount customer = user(CUSTOMER_ID);
        WorkCard card = workCard(WorkCardStatus.PLANNED, executor);

        givenFullCycleActors(executor, customer, card);

        workCardService.transition(EXECUTOR_ID, WORK_CARD_ID, transition(WorkCardStatus.IN_PROGRESS));
        workCardService.submit(EXECUTOR_ID, WORK_CARD_ID, List.of(photo("first.jpg")), null);
        workCardService.transition(CUSTOMER_ID, WORK_CARD_ID, new TransitionRequest(WorkCardStatus.REWORK, "Fix it"));
        workCardService.transition(EXECUTOR_ID, WORK_CARD_ID, transition(WorkCardStatus.IN_PROGRESS));
        workCardService.submit(EXECUTOR_ID, WORK_CARD_ID, List.of(photo("second.jpg")), null);
        workCardService.transition(CUSTOMER_ID, WORK_CARD_ID, transition(WorkCardStatus.AWAITING_PAYMENT));
        workCardService.transition(CUSTOMER_ID, WORK_CARD_ID, transition(WorkCardStatus.PAID));

        assertThat(card.getStatus()).isEqualTo(WorkCardStatus.PAID);
        assertHistorySequence(
                tuple(WorkCardStatus.PLANNED, WorkCardStatus.IN_PROGRESS),
                tuple(WorkCardStatus.IN_PROGRESS, WorkCardStatus.ON_REVIEW),
                tuple(WorkCardStatus.ON_REVIEW, WorkCardStatus.REWORK),
                tuple(WorkCardStatus.REWORK, WorkCardStatus.IN_PROGRESS),
                tuple(WorkCardStatus.IN_PROGRESS, WorkCardStatus.ON_REVIEW),
                tuple(WorkCardStatus.ON_REVIEW, WorkCardStatus.AWAITING_PAYMENT),
                tuple(WorkCardStatus.AWAITING_PAYMENT, WorkCardStatus.PAID)
        );
        verify(submissions, times(2)).save(any(WorkSubmission.class));
        verify(media, times(2)).save(any(MediaAttachment.class));
        verify(comments).save(any(CardComment.class));
    }

    @Test
    void fullCycleWithTwoReworksKeepsOnReviewAsDecisionPoint() {
        UserAccount executor = user(EXECUTOR_ID);
        UserAccount customer = user(CUSTOMER_ID);
        WorkCard card = workCard(WorkCardStatus.PLANNED, executor);

        givenFullCycleActors(executor, customer, card);

        workCardService.transition(EXECUTOR_ID, WORK_CARD_ID, transition(WorkCardStatus.IN_PROGRESS));
        workCardService.submit(EXECUTOR_ID, WORK_CARD_ID, List.of(photo("first.jpg")), null);
        workCardService.transition(CUSTOMER_ID, WORK_CARD_ID, new TransitionRequest(WorkCardStatus.REWORK, "First rework"));
        workCardService.transition(EXECUTOR_ID, WORK_CARD_ID, transition(WorkCardStatus.IN_PROGRESS));
        workCardService.submit(EXECUTOR_ID, WORK_CARD_ID, List.of(photo("second.jpg")), null);
        workCardService.transition(CUSTOMER_ID, WORK_CARD_ID, new TransitionRequest(WorkCardStatus.REWORK, "Second rework"));
        workCardService.transition(EXECUTOR_ID, WORK_CARD_ID, transition(WorkCardStatus.IN_PROGRESS));
        workCardService.submit(EXECUTOR_ID, WORK_CARD_ID, List.of(photo("third.jpg")), null);
        workCardService.transition(CUSTOMER_ID, WORK_CARD_ID, transition(WorkCardStatus.AWAITING_PAYMENT));
        workCardService.transition(CUSTOMER_ID, WORK_CARD_ID, transition(WorkCardStatus.PAID));

        assertThat(card.getStatus()).isEqualTo(WorkCardStatus.PAID);
        assertHistorySequence(
                tuple(WorkCardStatus.PLANNED, WorkCardStatus.IN_PROGRESS),
                tuple(WorkCardStatus.IN_PROGRESS, WorkCardStatus.ON_REVIEW),
                tuple(WorkCardStatus.ON_REVIEW, WorkCardStatus.REWORK),
                tuple(WorkCardStatus.REWORK, WorkCardStatus.IN_PROGRESS),
                tuple(WorkCardStatus.IN_PROGRESS, WorkCardStatus.ON_REVIEW),
                tuple(WorkCardStatus.ON_REVIEW, WorkCardStatus.REWORK),
                tuple(WorkCardStatus.REWORK, WorkCardStatus.IN_PROGRESS),
                tuple(WorkCardStatus.IN_PROGRESS, WorkCardStatus.ON_REVIEW),
                tuple(WorkCardStatus.ON_REVIEW, WorkCardStatus.AWAITING_PAYMENT),
                tuple(WorkCardStatus.AWAITING_PAYMENT, WorkCardStatus.PAID)
        );
        verify(submissions, times(3)).save(any(WorkSubmission.class));
        verify(media, times(3)).save(any(MediaAttachment.class));
        verify(comments, times(2)).save(any(CardComment.class));
    }

    private void givenTransitionActor(Long actorId, UserAccount actor, ObjectRole role, WorkCard card) {
        givenCardAccess(actorId, card);
        given(users.findById(actorId)).willReturn(Optional.of(actor));
        given(accessService.requireMembership(OBJECT_ID, actorId)).willReturn(member(actor, role));
    }

    private void givenFullCycleActors(UserAccount executor, UserAccount customer, WorkCard card) {
        givenCardAccess(EXECUTOR_ID, card);
        givenCardAccess(CUSTOMER_ID, card);
        given(users.findById(EXECUTOR_ID)).willReturn(Optional.of(executor));
        given(users.findById(CUSTOMER_ID)).willReturn(Optional.of(customer));
        given(accessService.requireMembership(OBJECT_ID, EXECUTOR_ID)).willReturn(member(executor, ObjectRole.EXECUTOR));
        given(accessService.requireMembership(OBJECT_ID, CUSTOMER_ID)).willReturn(member(customer, ObjectRole.CUSTOMER));
        givenPhotoLimits();
        givenStoredPhotos();
    }

    private void givenCardAccess(Long userId, WorkCard card) {
        given(accessService.requireWorkCardAccess(WORK_CARD_ID, userId)).willReturn(card);
    }

    private void givenPhotoLimits() {
        givenMinimumPhotoCount();
        given(fileProperties.getMaxPhotoCount()).willReturn(10);

    }
    private  void givenMinimumPhotoCount(){
        given(fileProperties.getMinPhotoCount()).willReturn(1);
    }


    private void givenStoredPhotos() {
        given(submissions.save(any(WorkSubmission.class))).willAnswer(invocation -> {
            WorkSubmission submission = invocation.getArgument(0);
            setId(submission, 500L);
            return submission;
        });
        given(media.findBySubmissionIdOrderByCreatedAtAsc(500L)).willReturn(List.of());
        given(files.storePhoto(any(MultipartFile.class))).willAnswer(invocation -> {
            MultipartFile file = invocation.getArgument(0);
            return new FileStorageService.StoredFile(
                    file.getOriginalFilename(),
                    "/tmp/" + file.getOriginalFilename(),
                    "image/jpeg",
                    file.getSize()
            );
        });
    }

    private void assertLastHistory(WorkCardStatus from, WorkCardStatus to, UserAccount actor, String comment) {
        ArgumentCaptor<StatusEvent> eventCaptor = ArgumentCaptor.forClass(StatusEvent.class);
        verify(statusEvents).save(eventCaptor.capture());
        StatusEvent event = eventCaptor.getValue();
        assertThat(event.getOldStatus()).isEqualTo(from);
        assertThat(event.getNewStatus()).isEqualTo(to);
        assertThat(event.getChangedBy()).isSameAs(actor);
        assertThat(event.getComment()).isEqualTo(comment);
    }

    private void assertHistorySequence(org.assertj.core.groups.Tuple... expectedTransitions) {
        ArgumentCaptor<StatusEvent> eventCaptor = ArgumentCaptor.forClass(StatusEvent.class);
        verify(statusEvents, times(expectedTransitions.length)).save(eventCaptor.capture());
        assertThat(eventCaptor.getAllValues())
                .extracting(StatusEvent::getOldStatus, StatusEvent::getNewStatus)
                .containsExactly(expectedTransitions);
    }

    private void assertApiError(ApiException ex, HttpStatus status, String code) {
        assertThat(ex.getStatus()).isEqualTo(status);
        assertThat(ex.getCode()).isEqualTo(code);
    }

    private TransitionRequest transition(WorkCardStatus targetStatus) {
        return new TransitionRequest(targetStatus, null);
    }

    private UpdateWorkCardRequest updateRequest() {
        return new UpdateWorkCardRequest(
                "Updated title",
                "Updated description",
                BigDecimal.valueOf(1250),
                LocalDate.of(2026, 9, 20)
        );
    }

    private List<MultipartFile> photos(int count) {
        return IntStream.rangeClosed(1, count)
                .mapToObj(index -> photo("photo-" + index + ".jpg"))
                .map(MultipartFile.class::cast)
                .toList();
    }

    private MultipartFile photo(String originalFilename) {
        byte[] jpegBytes = new byte[1024];
        jpegBytes[0] = (byte) 0xFF;
        jpegBytes[1] = (byte) 0xD8;
        jpegBytes[2] = (byte) 0xFF;
        return new MockMultipartFile(
                "files",
                originalFilename,
                "image/jpeg",
                jpegBytes
        );
    }

    private MultipartFile emptyPhoto() {
        return new MockMultipartFile("files", "empty.jpg", "image/jpeg", new byte[0]);
    }

    private UserAccount user(Long id) {
        UserAccount user = new UserAccount();
        setId(user, id);
        user.setName("User " + id);
        user.setEmail("user-" + id + "@example.test");
        user.setPasswordHash("hash");
        return user;
    }

    private WorkCard workCard(WorkCardStatus status, UserAccount executor) {
        RepairObject object = repairObject();
        WorkCard card = new WorkCard();
        setId(card, WORK_CARD_ID);
        card.setObject(object);
        card.setAssignedExecutor(executor);
        card.setTitle("Original title");
        card.setDescription("Original description");
        card.setPrice(BigDecimal.valueOf(1000));
        card.setDeadline(LocalDate.of(2026, 9, 15));
        card.setStatus(status);
        return card;
    }

    private RepairObject repairObject() {
        RepairObject object = new RepairObject();
        setId(object, OBJECT_ID);
        object.setName("Apartment renovation");
        object.setAddress("Example street, 1");
        object.setDescription("Repair object");
        object.setPlannedStartDate(LocalDate.of(2026, 9, 1));
        object.setPlannedEndDate(LocalDate.of(2026, 9, 30));
        object.setCreatedBy(user(CUSTOMER_ID));
        return object;
    }

    private ObjectMember member(UserAccount user, ObjectRole role) {
        ObjectMember member = new ObjectMember();
        member.setObject(repairObject());
        member.setUser(user);
        member.setRole(role);
        return member;
    }

    private void setId(Object target, Long id) {
        ReflectionTestUtils.setField(target, "id", id);
    }
}
