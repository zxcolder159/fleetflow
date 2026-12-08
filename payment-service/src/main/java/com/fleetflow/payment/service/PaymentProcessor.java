package com.fleetflow.payment.service;

import com.fleetflow.payment.config.PaymentAsyncConfiguration;
import com.fleetflow.payment.enums.PaymentStatus;
import com.fleetflow.payment.gateway.MockPaymentGateway;
import com.fleetflow.payment.gateway.MockPaymentOutcome;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentProcessor {

    private final MockPaymentGateway gateway;
    private final PaymentStatusService paymentStatusService;

    @Async(PaymentAsyncConfiguration.PAYMENT_EXECUTOR)
    public void process(UUID id, MockPaymentOutcome outcome) {
        boolean approved;
        try {
            approved = gateway.charge(outcome);
        } catch (InterruptedException exception) {
            try {
                paymentStatusService.changeStatus(id, PaymentStatus.FAILED, "Payment processing was interrupted");
            } finally {
                Thread.currentThread().interrupt();
            }
            return;
        } catch (RuntimeException exception) {
            log.error("Payment gateway failed for payment {}", id, exception);
            paymentStatusService.changeStatus(id, PaymentStatus.FAILED, "Payment gateway error");
            return;
        }

        if (approved) {
            paymentStatusService.changeStatus(id, PaymentStatus.COMPLETED, null);
        } else {
            paymentStatusService.changeStatus(id, PaymentStatus.FAILED, "Payment declined by the mock gateway");
        }
    }
}
