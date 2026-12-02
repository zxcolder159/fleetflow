package com.fleetflow.order.enums;

import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static com.fleetflow.order.enums.OrderStatus.CANCELLED;
import static com.fleetflow.order.enums.OrderStatus.COURIER_ASSIGNED;
import static com.fleetflow.order.enums.OrderStatus.CREATED;
import static com.fleetflow.order.enums.OrderStatus.DELIVERED;
import static com.fleetflow.order.enums.OrderStatus.PAID;
import static com.fleetflow.order.enums.OrderStatus.PAYMENT_FAILED;
import static com.fleetflow.order.enums.OrderStatus.PICKED_UP;
import static org.junit.jupiter.api.Assertions.assertEquals;

class OrderStatusTest {

    private static final Map<OrderStatus, Set<OrderStatus>> ALLOWED_TRANSITIONS = Map.of(
            CREATED, Set.of(PAID, PAYMENT_FAILED, CANCELLED),
            PAYMENT_FAILED, Set.of(PAID, CANCELLED),
            PAID, Set.of(COURIER_ASSIGNED, CANCELLED),
            COURIER_ASSIGNED, Set.of(PICKED_UP, CANCELLED),
            PICKED_UP, Set.of(DELIVERED),
            DELIVERED, Set.of(),
            CANCELLED, Set.of());

    @ParameterizedTest(name = "{0}")
    @EnumSource(OrderStatus.class)
    void allowsExactlyTheTransitionsDefinedForEachStatus(OrderStatus current) {
        Set<OrderStatus> reachable = Arrays.stream(OrderStatus.values())
                .filter(current::canTransitionTo)
                .collect(Collectors.toSet());

        assertEquals(ALLOWED_TRANSITIONS.get(current), reachable);
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(OrderStatus.class)
    void allowsCancellationOnlyBeforeTheCourierPicksUpTheOrder(OrderStatus current) {
        assertEquals(ALLOWED_TRANSITIONS.get(current).contains(CANCELLED), current.isCancellable());
    }
}
