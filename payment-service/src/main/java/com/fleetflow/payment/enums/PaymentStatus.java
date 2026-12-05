package com.fleetflow.payment.enums;

public enum PaymentStatus {
    PENDING,
    COMPLETED,
    FAILED,
    REFUNDED;

    public boolean canTransitionTo(PaymentStatus nextStatus) {
        return switch (this) {
            case PENDING -> nextStatus == COMPLETED || nextStatus == FAILED;
            case COMPLETED -> nextStatus == REFUNDED;
            case FAILED, REFUNDED -> false;
        };
    }
}
