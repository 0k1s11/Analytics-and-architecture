package com.repaircontrol;

import com.repaircontrol.domain.WorkCardStatus;
import com.repaircontrol.error.ApiException;
import com.repaircontrol.service.StatusMachine;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.HttpStatus;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StatusMachineTest {
    private record Transition(WorkCardStatus from, WorkCardStatus to) {
    }

    private static final List<Transition> ALLOWED_TRANSITIONS = List.of(
            new Transition(WorkCardStatus.PLANNED, WorkCardStatus.IN_PROGRESS),
            new Transition(WorkCardStatus.IN_PROGRESS, WorkCardStatus.ON_REVIEW),
            new Transition(WorkCardStatus.ON_REVIEW, WorkCardStatus.AWAITING_PAYMENT),
            new Transition(WorkCardStatus.AWAITING_PAYMENT, WorkCardStatus.PAID),
            new Transition(WorkCardStatus.ON_REVIEW, WorkCardStatus.REWORK),
            new Transition(WorkCardStatus.REWORK, WorkCardStatus.IN_PROGRESS)
    );

    @ParameterizedTest
    @MethodSource("allowedTransitions")
    void allowsOnlyScenario46Transitions(WorkCardStatus from, WorkCardStatus to) {
        StatusMachine.assertAllowed(from, to);
    }

    @ParameterizedTest
    @MethodSource("rejectedTransitions")
    void rejectsAllTransitionsOutsideScenario46With409(WorkCardStatus from, WorkCardStatus to) {
        ApiException ex = assertThrows(ApiException.class, () -> StatusMachine.assertAllowed(from, to));

        assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(ex.getCode()).isEqualTo("INVALID_STATUS_TRANSITION");
    }

    private static Stream<Arguments> allowedTransitions() {
        return ALLOWED_TRANSITIONS.stream()
                .map(transition -> Arguments.of(transition.from(), transition.to()));
    }

    private static Stream<Arguments> rejectedTransitions() {
        return Arrays.stream(WorkCardStatus.values())
                .flatMap(from -> Arrays.stream(WorkCardStatus.values())
                        .filter(to -> !ALLOWED_TRANSITIONS.contains(new Transition(from, to)))
                        .map(to -> Arguments.of(from, to)));
    }
}
