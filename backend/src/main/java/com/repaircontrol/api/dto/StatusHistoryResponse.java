package com.repaircontrol.api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.repaircontrol.domain.WorkCardStatus;

import java.time.Instant;

public record StatusHistoryResponse(
        Long id,
        @JsonProperty("work_card_id") Long workCardId,
        @JsonProperty("changed_by") Long changedBy,
        @JsonProperty("changed_by_name") String changedByName,
        @JsonProperty("old_status") WorkCardStatus oldStatus,
        @JsonProperty("new_status") WorkCardStatus newStatus,
        String comment,
        @JsonProperty("created_at") Instant createdAt
) {
}
