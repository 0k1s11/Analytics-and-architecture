package com.repaircontrol.api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.List;

public record SubmissionResponse(
        Long id,
        @JsonProperty("work_card_id") Long workCardId,
        @JsonProperty("submitted_by") Long submittedBy,
        @JsonProperty("submitted_at") Instant submittedAt,
        List<MediaResponse> media
) {
}
