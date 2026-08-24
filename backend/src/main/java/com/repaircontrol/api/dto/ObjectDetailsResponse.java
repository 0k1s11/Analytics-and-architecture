package com.repaircontrol.api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.repaircontrol.domain.ObjectRole;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record ObjectDetailsResponse(
        Long id,
        String name,
        String address,
        ObjectRole role,
        String description,
        @JsonProperty("planned_start_date") LocalDate plannedStartDate,
        @JsonProperty("planned_end_date") LocalDate plannedEndDate,
        @JsonProperty("total_cost") BigDecimal totalCost,
        @JsonProperty("awaiting_payment") BigDecimal awaitingPayment,
        BigDecimal paid,
        @JsonProperty("created_at") Instant createdAt
) {
}
