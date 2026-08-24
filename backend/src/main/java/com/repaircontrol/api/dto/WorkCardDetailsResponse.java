package com.repaircontrol.api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.repaircontrol.domain.WorkCardStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record WorkCardDetailsResponse(
        Long id,
        @JsonProperty("object_id") Long objectId,
        @JsonProperty("assigned_executor_id") Long assignedExecutorId,
        String title,
        String description,
        BigDecimal price,
        LocalDate deadline,
        WorkCardStatus status,
        @JsonProperty("created_at") Instant createdAt,
        @JsonProperty("updated_at") Instant updatedAt,
        List<SubmissionResponse> submissions,
        List<CommentResponse> comments,
        @JsonProperty("status_history") List<StatusHistoryResponse> statusHistory
) {
}
