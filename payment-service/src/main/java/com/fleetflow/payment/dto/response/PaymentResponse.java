package com.fleetflow.payment.dto.response;

import com.fleetflow.payment.enums.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Текущее состояние сохранённого платежа.
 *
 * @param id идентификатор платежа
 * @param orderId идентификатор заказа
 * @param customerId идентификатор клиента
 * @param amount сумма платежа
 * @param currency код валюты
 * @param paymentStatus текущий статус платежа
 * @param failureReason причина неуспешной оплаты, если она указана
 * @param createdAt момент создания платежа
 * @param updatedAt момент последнего изменения платежа
 * @param version версия записи для обнаружения конкурирующих изменений
 */
public record PaymentResponse(
        UUID id,
        Long orderId,
        UUID customerId,
        BigDecimal amount,
        String currency,
        PaymentStatus paymentStatus,
        String failureReason,
        Instant createdAt,
        Instant updatedAt,
        Long version) {
}
