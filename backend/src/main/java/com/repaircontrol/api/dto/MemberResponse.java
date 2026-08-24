package com.repaircontrol.api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.repaircontrol.domain.ObjectRole;

import java.time.Instant;

public record MemberResponse(
        Long id,
        @JsonProperty("object_id") Long objectId,
        @JsonProperty("user_id") Long userId,
        String name,
        String email,
        ObjectRole role,
        @JsonProperty("created_at") Instant createdAt
) {
}
