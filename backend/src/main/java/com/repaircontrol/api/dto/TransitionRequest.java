package com.repaircontrol.api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.repaircontrol.domain.WorkCardStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TransitionRequest(
        @NotNull @JsonProperty("target_status") WorkCardStatus targetStatus,
        @Size(max = 2000) String comment
) {
}
