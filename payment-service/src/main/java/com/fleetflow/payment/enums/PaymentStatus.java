package com.fleetflow.payment.enums;

public enum PaymentStatus {
    PENDING,
    PROCESSING,
    COMPLETED,
    FAILED,
    REFUNDED;

    public boolean canTransitionTo(PaymentStatus nextStatus) {
        return switch (this) {
            case PENDING -> nextStatus == PROCESSING;
            case PROCESSING -> nextStatus == COMPLETED || nextStatus == FAILED;
            case COMPLETED -> nextStatus == REFUNDED;
            case FAILED, REFUNDED -> false;
        };
    }
}
