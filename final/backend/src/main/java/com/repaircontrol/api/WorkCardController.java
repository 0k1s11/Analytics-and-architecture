package com.repaircontrol.api;

import com.repaircontrol.api.dto.CommentResponse;
import com.repaircontrol.api.dto.CreateCommentRequest;
import com.repaircontrol.api.dto.StatusHistoryResponse;
import com.repaircontrol.api.dto.SubmissionResponse;
import com.repaircontrol.api.dto.TransitionRequest;
import com.repaircontrol.api.dto.UpdateWorkCardRequest;
import com.repaircontrol.api.dto.WorkCardDetailsResponse;
import com.repaircontrol.api.dto.WorkCardResponse;
import com.repaircontrol.security.CurrentUser;
import com.repaircontrol.service.WorkCardService;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/work-cards")
public class WorkCardController {
    private final WorkCardService workCardService;

    public WorkCardController(WorkCardService workCardService) {
        this.workCardService = workCardService;
    }

    @GetMapping("/{id}")
    public WorkCardDetailsResponse get(@PathVariable Long id) {
        return workCardService.get(CurrentUser.require().getId(), id);
    }

    @PatchMapping("/{id}")
    public WorkCardResponse update(@PathVariable Long id, @Valid @RequestBody UpdateWorkCardRequest request) {
        return workCardService.update(CurrentUser.require().getId(), id, request);
    }

    @PostMapping("/{id}/transitions")
    public WorkCardResponse transition(@PathVariable Long id, @Valid @RequestBody TransitionRequest request) {
        return workCardService.transition(CurrentUser.require().getId(), id, request);
    }

    @PostMapping(value = "/{id}/submissions", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public SubmissionResponse submit(
            @PathVariable Long id,
            @Parameter(description = "Фото результата, 1–10 файлов JPG/PNG/WebP")
            @RequestPart("files") List<MultipartFile> files,
            @Parameter(description = "Опционально 1 видео MP4/WebM до 50 МБ")
            @RequestPart(value = "video", required = false) MultipartFile video
    ) {
        return workCardService.submit(CurrentUser.require().getId(), id, files, video);
    }

    @GetMapping("/{id}/comments")
    public List<CommentResponse> comments(@PathVariable Long id) {
        return workCardService.listComments(CurrentUser.require().getId(), id);
    }

    @PostMapping("/{id}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public CommentResponse addComment(@PathVariable Long id, @Valid @RequestBody CreateCommentRequest request) {
        return workCardService.comment(CurrentUser.require().getId(), id, request);
    }

    @GetMapping("/{id}/status-history")
    public List<StatusHistoryResponse> history(@PathVariable Long id) {
        return workCardService.history(CurrentUser.require().getId(), id);
    }
}
