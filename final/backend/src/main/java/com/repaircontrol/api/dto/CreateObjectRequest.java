package com.repaircontrol.api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreateObjectRequest(
        @NotBlank @Size(max = 200) String name,
        @NotBlank @Size(max = 500) String address,
        @NotBlank String description,
        @NotNull @JsonProperty("planned_start_date") LocalDate plannedStartDate,
        @NotNull @JsonProperty("planned_end_date") LocalDate plannedEndDate
) {
}
