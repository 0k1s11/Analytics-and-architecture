package com.repaircontrol.service;

import com.repaircontrol.api.dto.CommentResponse;
import com.repaircontrol.api.dto.CreateCommentRequest;
import com.repaircontrol.api.dto.CreateWorkCardRequest;
import com.repaircontrol.api.dto.MediaResponse;
import com.repaircontrol.api.dto.StatusHistoryResponse;
import com.repaircontrol.api.dto.SubmissionResponse;
import com.repaircontrol.api.dto.TransitionRequest;
import com.repaircontrol.api.dto.UpdateWorkCardRequest;
import com.repaircontrol.api.dto.WorkCardDetailsResponse;
import com.repaircontrol.api.dto.WorkCardResponse;
import com.repaircontrol.config.FileStorageProperties;
import com.repaircontrol.domain.CardComment;
import com.repaircontrol.domain.MediaAttachment;
import com.repaircontrol.domain.ObjectRole;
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
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
public class WorkCardService {
    private final WorkCardRepository workCards;
    private final WorkSubmissionRepository submissions;
    private final MediaAttachmentRepository media;
    private final CardCommentRepository comments;
    private final StatusEventRepository statusEvents;
    private final UserAccountRepository users;
    private final AccessService accessService;
    private final FileStorageService files;
    private final FileStorageProperties fileProperties;

    public WorkCardService(
            WorkCardRepository workCards,
            WorkSubmissionRepository submissions,
            MediaAttachmentRepository media,
            CardCommentRepository comments,
            StatusEventRepository statusEvents,
            UserAccountRepository users,
            AccessService accessService,
            FileStorageService files,
            FileStorageProperties fileProperties
    ) {
        this.workCards = workCards;
        this.submissions = submissions;
        this.media = media;
        this.comments = comments;
        this.statusEvents = statusEvents;
        this.users = users;
        this.accessService = accessService;
        this.files = files;
        this.fileProperties = fileProperties;
    }

    @Transactional
    public WorkCardResponse create(Long userId, Long objectId, CreateWorkCardRequest request) {
        accessService.requireRole(objectId, userId, ObjectRole.EXECUTOR);
        UserAccount executor = users.findById(userId).orElseThrow();
        var object = accessService.requireObject(objectId);
        assertDeadlineInPlan(object.getPlannedStartDate(), object.getPlannedEndDate(), request.deadline());
        WorkCard card = new WorkCard();
        card.setObject(object);
        card.setAssignedExecutor(executor);
        card.setTitle(request.title());
        card.setDescription(request.description());
        card.setPrice(request.price());
        card.setDeadline(request.deadline());
        card.setStatus(WorkCardStatus.PLANNED);
        workCards.save(card);
        recordStatus(card, executor, WorkCardStatus.PLANNED, WorkCardStatus.PLANNED, "Карточка создана");
        return toCard(card);
    }

    @Transactional(readOnly = true)
    public List<WorkCardResponse> listByObject(Long userId, Long objectId) {
        accessService.requireMembership(objectId, userId);
        return workCards.findByObjectIdOrderByCreatedAtDesc(objectId).stream().map(this::toCard).toList();
    }

    @Transactional(readOnly = true)
    public WorkCardDetailsResponse get(Long userId, Long workCardId) {
        WorkCard card = accessService.requireWorkCardAccess(workCardId, userId);
        return toDetails(card);
    }

    @Transactional
    public WorkCardResponse update(Long userId, Long workCardId, UpdateWorkCardRequest request) {
        WorkCard card = accessService.requireWorkCardAccess(workCardId, userId);
        requireAssignee(card, userId);
        if (card.getStatus() != WorkCardStatus.PLANNED) {
            throw new ApiException("CONFLICT", "Карточку можно менять только в статусе PLANNED", HttpStatus.CONFLICT);
        }
        if (request.title() != null) {
            card.setTitle(request.title());
        }
        if (request.description() != null) {
            card.setDescription(request.description());
        }
        if (request.price() != null) {
            card.setPrice(request.price());
        }
        if (request.deadline() != null) {
            assertDeadlineInPlan(
                    card.getObject().getPlannedStartDate(),
                    card.getObject().getPlannedEndDate(),
                    request.deadline()
            );
            card.setDeadline(request.deadline());
        }
        return toCard(card);
    }

    @Transactional
    public WorkCardResponse transition(Long userId, Long workCardId, TransitionRequest request) {
        WorkCard card = accessService.requireWorkCardAccess(workCardId, userId);
        UserAccount actor = users.findById(userId).orElseThrow();
        WorkCardStatus target = request.targetStatus();
        ObjectRole role = accessService.requireMembership(card.getObject().getId(), userId).getRole();

        switch (target) {
            case IN_PROGRESS -> {
                requireAssignee(card, userId);
                StatusMachine.assertAllowed(card.getStatus(), WorkCardStatus.IN_PROGRESS);
            }
            case REWORK -> {
                requireCustomer(role);
                StatusMachine.assertAllowed(card.getStatus(), WorkCardStatus.REWORK);
                if (request.comment() == null || request.comment().isBlank()) {
                    throw new ApiException("VALIDATION_ERROR", "Для возврата на доработку нужен комментарий", HttpStatus.BAD_REQUEST);
                }
                addComment(card, actor, request.comment());
            }
            case AWAITING_PAYMENT -> {
                requireCustomer(role);
                StatusMachine.assertAllowed(card.getStatus(), WorkCardStatus.AWAITING_PAYMENT);
            }
            case PAID -> {
                requireCustomer(role);
                StatusMachine.assertAllowed(card.getStatus(), WorkCardStatus.PAID);
            }
            default -> throw new ApiException("VALIDATION_ERROR", "Этот статус нельзя выставить через transitions", HttpStatus.BAD_REQUEST);
        }

        WorkCardStatus old = card.getStatus();
        card.setStatus(target);
        recordStatus(card, actor, old, target, request.comment());
        return toCard(card);
    }

    @Transactional
    public SubmissionResponse submit(
            Long userId,
            Long workCardId,
            List<MultipartFile> photos,
            MultipartFile video
    ) {
        WorkCard card = accessService.requireWorkCardAccess(workCardId, userId);
        requireAssignee(card, userId);
        StatusMachine.assertAllowed(card.getStatus(), WorkCardStatus.ON_REVIEW);
        int count = photos == null ? 0 : (int) photos.stream().filter(f -> f != null && !f.isEmpty()).count();
        if (count < fileProperties.getMinPhotoCount() || count > fileProperties.getMaxPhotoCount()) {
            throw new ApiException(
                    "VALIDATION_ERROR",
                    "Нужно от 1 до 10 фото",
                    HttpStatus.BAD_REQUEST
            );
        }
        UserAccount executor = users.findById(userId).orElseThrow();
        WorkSubmission submission = new WorkSubmission();
        submission.setWorkCard(card);
        submission.setSubmittedBy(executor);
        submissions.save(submission);

        for (MultipartFile photo : photos) {
            if (photo == null || photo.isEmpty()) {
                continue;
            }
            FileStorageService.StoredFile stored = storeSubmissionPhoto(photo);
            MediaAttachment attachment = new MediaAttachment();
            attachment.setSubmission(submission);
            attachment.setFileName(stored.originalName());
            attachment.setFilePath(stored.path());
            attachment.setMimeType(stored.mimeType());
            attachment.setFileSize(stored.size());
            media.save(attachment);
            submission.getMedia().add(attachment);
        }

        if (video != null && !video.isEmpty()) {
            FileStorageService.StoredFile stored = files.storeVideo(video);
            MediaAttachment attachment = new MediaAttachment();
            attachment.setSubmission(submission);
            attachment.setFileName(stored.originalName());
            attachment.setFilePath(stored.path());
            attachment.setMimeType(stored.mimeType());
            attachment.setFileSize(stored.size());
            media.save(attachment);
            submission.getMedia().add(attachment);
        }

        WorkCardStatus old = card.getStatus();
        card.setStatus(WorkCardStatus.ON_REVIEW);
        recordStatus(card, executor, old, WorkCardStatus.ON_REVIEW, null);
        return toSubmission(submission);
    }

    @Transactional
    public CommentResponse comment(Long userId, Long workCardId, CreateCommentRequest request) {
        WorkCard card = accessService.requireWorkCardAccess(workCardId, userId);
        UserAccount author = users.findById(userId).orElseThrow();
        CardComment comment = addComment(card, author, request.content());
        return toComment(comment);
    }

    @Transactional(readOnly = true)
    public List<CommentResponse> listComments(Long userId, Long workCardId) {
        accessService.requireWorkCardAccess(workCardId, userId);
        return comments.findByWorkCardIdOrderByCreatedAtAsc(workCardId).stream().map(this::toComment).toList();
    }

    @Transactional(readOnly = true)
    public List<StatusHistoryResponse> history(Long userId, Long workCardId) {
        accessService.requireWorkCardAccess(workCardId, userId);
        return statusEvents.findByWorkCardIdOrderByCreatedAtAsc(workCardId).stream().map(this::toHistory).toList();
    }

    private CardComment addComment(WorkCard card, UserAccount author, String content) {
        CardComment comment = new CardComment();
        comment.setWorkCard(card);
        comment.setAuthor(author);
        comment.setContent(content);
        return comments.save(comment);
    }

    private void recordStatus(WorkCard card, UserAccount actor, WorkCardStatus from, WorkCardStatus to, String comment) {
        StatusEvent event = new StatusEvent();
        event.setWorkCard(card);
        event.setChangedBy(actor);
        event.setOldStatus(from);
        event.setNewStatus(to);
        event.setComment(comment);
        statusEvents.save(event);
    }

    private FileStorageService.StoredFile storeSubmissionPhoto(MultipartFile photo) {
        try {
            return files.storePhoto(photo);
        } catch (ApiException ex) {
            if (ex.getStatus() == HttpStatus.UNSUPPORTED_MEDIA_TYPE) {
                throw new ApiException("VALIDATION_ERROR", ex.getMessage(), HttpStatus.BAD_REQUEST);
            }
            throw ex;
        }
    }

    private void requireAssignee(WorkCard card, Long userId) {
        if (!card.isAssignedTo(userId)) {
            throw new ApiException("FORBIDDEN", "Действие доступно только назначенному исполнителю", HttpStatus.FORBIDDEN);
        }
    }

    private void assertDeadlineInPlan(
            java.time.LocalDate planStart,
            java.time.LocalDate planEnd,
            java.time.LocalDate deadline
    ) {
        if (deadline == null || planStart == null || planEnd == null) {
            return;
        }
        if (deadline.isBefore(planStart) || deadline.isAfter(planEnd)) {
            throw new ApiException(
                    "VALIDATION_ERROR",
                    "Срок карточки должен быть внутри плана объекта: " + planStart + " — " + planEnd,
                    HttpStatus.BAD_REQUEST
            );
        }
    }

    private void requireCustomer(ObjectRole role) {
        if (role != ObjectRole.CUSTOMER) {
            throw new ApiException("FORBIDDEN", "Действие доступно только заказчику", HttpStatus.FORBIDDEN);
        }
    }

    private WorkCardResponse toCard(WorkCard card) {
        return new WorkCardResponse(
                card.getId(),
                card.getObject().getId(),
                card.getAssignedExecutor().getId(),
                card.getTitle(),
                card.getDescription(),
                card.getPrice(),
                card.getDeadline(),
                card.getStatus(),
                card.getCreatedAt(),
                card.getUpdatedAt()
        );
    }

    private WorkCardDetailsResponse toDetails(WorkCard card) {
        List<SubmissionResponse> submissionResponses = submissions.findByWorkCardIdOrderBySubmittedAtAsc(card.getId())
                .stream()
                .map(this::toSubmission)
                .toList();
        List<CommentResponse> commentResponses = comments.findByWorkCardIdOrderByCreatedAtAsc(card.getId())
                .stream()
                .map(this::toComment)
                .toList();
        List<StatusHistoryResponse> history = statusEvents.findByWorkCardIdOrderByCreatedAtAsc(card.getId())
                .stream()
                .map(this::toHistory)
                .toList();
        return new WorkCardDetailsResponse(
                card.getId(),
                card.getObject().getId(),
                card.getAssignedExecutor().getId(),
                card.getTitle(),
                card.getDescription(),
                card.getPrice(),
                card.getDeadline(),
                card.getStatus(),
                card.getCreatedAt(),
                card.getUpdatedAt(),
                submissionResponses,
                commentResponses,
                history
        );
    }

    private SubmissionResponse toSubmission(WorkSubmission submission) {
        List<MediaResponse> mediaResponses = media.findBySubmissionIdOrderByCreatedAtAsc(submission.getId())
                .stream()
                .map(this::toMedia)
                .toList();
        return new SubmissionResponse(
                submission.getId(),
                submission.getWorkCard().getId(),
                submission.getSubmittedBy().getId(),
                submission.getSubmittedAt(),
                mediaResponses
        );
    }

    private MediaResponse toMedia(MediaAttachment attachment) {
        return new MediaResponse(
                attachment.getId(),
                attachment.getSubmission().getId(),
                attachment.getFileName(),
                "/api/media/" + attachment.getId(),
                attachment.getMimeType(),
                attachment.getFileSize(),
                attachment.getCreatedAt()
        );
    }

    private CommentResponse toComment(CardComment comment) {
        return new CommentResponse(
                comment.getId(),
                comment.getWorkCard().getId(),
                comment.getAuthor().getId(),
                comment.getAuthor().getName(),
                comment.getContent(),
                comment.getCreatedAt()
        );
    }

    private StatusHistoryResponse toHistory(StatusEvent event) {
        return new StatusHistoryResponse(
                event.getId(),
                event.getWorkCard().getId(),
                event.getChangedBy().getId(),
                event.getChangedBy().getName(),
                event.getOldStatus(),
                event.getNewStatus(),
                event.getComment(),
                event.getCreatedAt()
        );
    }
}
