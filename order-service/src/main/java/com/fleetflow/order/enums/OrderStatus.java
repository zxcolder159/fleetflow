package com.fleetflow.order.enums;

import java.util.Set;

public enum OrderStatus {
    CREATED,
    PAID,
    COURIER_ASSIGNED,
    PICKED_UP,
    DELIVERED,
    CANCELLED,
    PAYMENT_FAILED;

    public boolean isCancellable() {
        return switch (this) {
            case CREATED, PAID, COURIER_ASSIGNED, PAYMENT_FAILED -> true;
            case PICKED_UP, DELIVERED, CANCELLED -> false;
        };
    }

    public boolean canTransitionTo(OrderStatus nextStatus) {
        return switch (this) {
            case CREATED -> Set.of(PAID, PAYMENT_FAILED, CANCELLED).contains(nextStatus);
            case PAYMENT_FAILED -> Set.of(PAID, CANCELLED).contains(nextStatus);
            case PAID -> Set.of(COURIER_ASSIGNED, CANCELLED).contains(nextStatus);
            case COURIER_ASSIGNED -> Set.of(PICKED_UP, CANCELLED).contains(nextStatus);
            case PICKED_UP -> Set.of(DELIVERED).contains(nextStatus);
            case DELIVERED, CANCELLED -> false; // Финальные статусы
        };
    }
}
