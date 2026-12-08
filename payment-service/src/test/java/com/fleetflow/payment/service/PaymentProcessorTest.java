package com.fleetflow.payment.service;

import com.fleetflow.payment.config.MockPaymentGatewayProperties;
import com.fleetflow.payment.enums.PaymentStatus;
import com.fleetflow.payment.gateway.MockPaymentGateway;
import com.fleetflow.payment.gateway.MockPaymentOutcome;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class PaymentProcessorTest {

    @Test
    void failsAnInterruptedPaymentAndRestoresTheInterruptFlag() {
        var gateway = new MockPaymentGateway(new MockPaymentGatewayProperties(90, 1, 1));
        var statusService = mock(PaymentStatusService.class);
        var processor = new PaymentProcessor(gateway, statusService);
        var id = UUID.randomUUID();

        Thread.currentThread().interrupt();
        try {
            processor.process(id, MockPaymentOutcome.SUCCESS);
            assertTrue(Thread.currentThread().isInterrupted());
        } finally {
            Thread.interrupted();
        }

        verify(statusService).changeStatus(id, PaymentStatus.FAILED, "Payment processing was interrupted");
    }
}
