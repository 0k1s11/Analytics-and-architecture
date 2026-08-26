package com.repaircontrol.api.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record UpdateWorkCardRequest(
        @Size(max = 200) String title,
        String description,
        @DecimalMin("0.00") BigDecimal price,
        LocalDate deadline
) {
}
