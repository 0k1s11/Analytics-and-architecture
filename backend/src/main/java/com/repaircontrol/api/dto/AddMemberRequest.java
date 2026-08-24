package com.repaircontrol.api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record AddMemberRequest(
        @NotNull @Positive @JsonProperty("user_id") Long userId
) {
}
