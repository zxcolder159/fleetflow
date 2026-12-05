package com.fleetflow.payment.dto.request;

import com.fleetflow.payment.enums.PaymentStatus;
import jakarta.validation.constraints.NotNull;

/**
 * Данные для внутренней операции смены статуса платежа.
 *
 * @param newStatus целевой статус, проверяемый по правилам жизненного цикла платежа
 * @param failureReason необязательная причина неуспешной оплаты для статуса {@code FAILED}
 */
public record UpdatePaymentStatusRequest(@NotNull PaymentStatus newStatus, String failureReason) {
}
