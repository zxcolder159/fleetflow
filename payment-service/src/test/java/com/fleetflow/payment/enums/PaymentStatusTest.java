package com.fleetflow.payment.enums;

import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static com.fleetflow.payment.enums.PaymentStatus.COMPLETED;
import static com.fleetflow.payment.enums.PaymentStatus.FAILED;
import static com.fleetflow.payment.enums.PaymentStatus.PENDING;
import static com.fleetflow.payment.enums.PaymentStatus.PROCESSING;
import static com.fleetflow.payment.enums.PaymentStatus.REFUNDED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class PaymentStatusTest {

    private static final Map<PaymentStatus, Set<PaymentStatus>> ALLOWED_TRANSITIONS = Map.of(
            PENDING, Set.of(PROCESSING),
            PROCESSING, Set.of(COMPLETED, FAILED),
            COMPLETED, Set.of(REFUNDED),
            FAILED, Set.of(),
            REFUNDED, Set.of());

    @ParameterizedTest
    @EnumSource(PaymentStatus.class)
    void allowsExactlyTheTransitionsDefinedForEachStatus(PaymentStatus current) {
        Set<PaymentStatus> reachable = Arrays.stream(PaymentStatus.values())
                .filter(current::canTransitionTo)
                .collect(Collectors.toSet());

        assertEquals(ALLOWED_TRANSITIONS.get(current), reachable);
        assertFalse(current.canTransitionTo(null));
    }
}
