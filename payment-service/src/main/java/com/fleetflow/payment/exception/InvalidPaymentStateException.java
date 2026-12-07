package com.fleetflow.payment.exception;

import com.fleetflow.payment.enums.PaymentStatus;

import java.util.UUID;

public class InvalidPaymentStateException extends RuntimeException {

    public InvalidPaymentStateException(UUID id, PaymentStatus currentStatus, PaymentStatus nextStatus) {
        super("Payment " + id + " cannot transition from " + currentStatus + " to " + nextStatus);
    }
}
