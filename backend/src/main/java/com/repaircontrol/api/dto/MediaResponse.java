package com.repaircontrol.api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

public record MediaResponse(
        Long id,
        @JsonProperty("submission_id") Long submissionId,
        @JsonProperty("file_name") String fileName,
        @JsonProperty("file_path") String filePath,
        @JsonProperty("mime_type") String mimeType,
        @JsonProperty("file_size") long fileSize,
        @JsonProperty("created_at") Instant createdAt
) {
}
