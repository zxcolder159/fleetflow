package com.fleetflow.payment.dto.request;

import com.fleetflow.payment.gateway.MockPaymentOutcome;

/** Режим симуляции. Если режим пропущен, шлюз выбирает результат случайно. */
public record ProcessPaymentRequest(MockPaymentOutcome outcome) {
}
