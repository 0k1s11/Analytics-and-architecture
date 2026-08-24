package com.repaircontrol.api.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateWorkCardRequest(
        @NotBlank @Size(max = 200) String title,
        @NotBlank String description,
        @NotNull @DecimalMin("0.00") BigDecimal price,
        @NotNull LocalDate deadline
) {
}
