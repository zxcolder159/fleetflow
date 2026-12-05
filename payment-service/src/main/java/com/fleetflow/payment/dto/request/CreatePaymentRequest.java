package com.fleetflow.payment.dto.request;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Входные данные для создания платежа в статусе {@code PENDING}.
 *
 * @param orderId идентификатор заказа
 * @param customerId идентификатор клиента
 * @param amount неотрицательная сумма с точностью до двух знаков после запятой
 * @param currency трёхбуквенный код валюты в верхнем регистре, например {@code RUB}
 */
public record CreatePaymentRequest(
        @NotNull @Positive Long orderId,
        @NotNull UUID customerId,
        @NotNull @PositiveOrZero @Digits(integer = 17, fraction = 2) BigDecimal amount,
        @NotNull @Pattern(regexp = "[A-Z]{3}") String currency) {
}
