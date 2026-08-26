package com.repaircontrol.service;

import com.repaircontrol.domain.MediaAttachment;
import com.repaircontrol.error.ApiException;
import com.repaircontrol.repo.MediaAttachmentRepository;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MediaService {
    private final MediaAttachmentRepository media;
    private final AccessService accessService;
    private final FileStorageService files;

    public MediaService(MediaAttachmentRepository media, AccessService accessService, FileStorageService files) {
        this.media = media;
        this.accessService = accessService;
        this.files = files;
    }

    @Transactional(readOnly = true)
    public MediaFile getFile(Long userId, Long mediaId) {
        MediaAttachment attachment = media.findById(mediaId)
                .orElseThrow(() -> new ApiException("NOT_FOUND", "Файл не найден", HttpStatus.NOT_FOUND));
        Long workCardId = attachment.getSubmission().getWorkCard().getId();
        accessService.requireWorkCardAccess(workCardId, userId);
        Resource resource = new FileSystemResource(files.resolveStored(attachment.getFilePath()));
        if (!resource.exists()) {
            throw new ApiException("NOT_FOUND", "Файл отсутствует на диске", HttpStatus.NOT_FOUND);
        }
        return new MediaFile(resource, attachment.getMimeType(), attachment.getFileName());
    }

    public record MediaFile(Resource resource, String mimeType, String fileName) {
    }
}
