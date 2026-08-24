package com.repaircontrol;

import com.repaircontrol.domain.WorkCardStatus;
import com.repaircontrol.error.ApiException;
import com.repaircontrol.service.StatusMachine;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StatusMachineTest {

    @Test
    void allowsHappyPath() {
        assertDoesNotThrow(() -> StatusMachine.assertAllowed(WorkCardStatus.PLANNED, WorkCardStatus.IN_PROGRESS));
        assertDoesNotThrow(() -> StatusMachine.assertAllowed(WorkCardStatus.IN_PROGRESS, WorkCardStatus.ON_REVIEW));
        assertDoesNotThrow(() -> StatusMachine.assertAllowed(WorkCardStatus.ON_REVIEW, WorkCardStatus.AWAITING_PAYMENT));
        assertDoesNotThrow(() -> StatusMachine.assertAllowed(WorkCardStatus.AWAITING_PAYMENT, WorkCardStatus.PAID));
    }

    @Test
    void allowsReworkLoop() {
        assertDoesNotThrow(() -> StatusMachine.assertAllowed(WorkCardStatus.ON_REVIEW, WorkCardStatus.REWORK));
        assertDoesNotThrow(() -> StatusMachine.assertAllowed(WorkCardStatus.REWORK, WorkCardStatus.IN_PROGRESS));
    }

    @Test
    void rejectsIllegalJump() {
        assertThrows(ApiException.class, () -> StatusMachine.assertAllowed(WorkCardStatus.PLANNED, WorkCardStatus.PAID));
        assertThrows(ApiException.class, () -> StatusMachine.assertAllowed(WorkCardStatus.PAID, WorkCardStatus.IN_PROGRESS));
    }
}
