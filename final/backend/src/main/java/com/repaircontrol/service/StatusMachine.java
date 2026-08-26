package com.repaircontrol.service;

import com.repaircontrol.domain.WorkCardStatus;
import com.repaircontrol.error.ApiException;
import org.springframework.http.HttpStatus;

public final class StatusMachine {
    private StatusMachine() {
    }

    public static void assertAllowed(WorkCardStatus from, WorkCardStatus to) {
        boolean allowed = switch (from) {
            case PLANNED -> to == WorkCardStatus.IN_PROGRESS;
            case IN_PROGRESS -> to == WorkCardStatus.ON_REVIEW;
            case ON_REVIEW -> to == WorkCardStatus.AWAITING_PAYMENT || to == WorkCardStatus.REWORK;
            case REWORK -> to == WorkCardStatus.IN_PROGRESS;
            case AWAITING_PAYMENT -> to == WorkCardStatus.PAID;
            case PAID -> false;
        };
        if (!allowed) {
            throw new ApiException(
                    "INVALID_STATUS_TRANSITION",
                    "Недопустимый переход статуса: " + from + " -> " + to,
                    HttpStatus.CONFLICT
            );
        }
    }
}
