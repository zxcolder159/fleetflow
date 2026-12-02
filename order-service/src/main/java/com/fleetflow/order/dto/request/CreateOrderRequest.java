package com.fleetflow.order.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Входные данные для создания заказа. Идентификатор и начальный статус назначает сервис.
 * Координаты передаются в десятичных градусах с точностью до шести знаков.
 *
 * @param customerId идентификатор клиента
 * @param courierId идентификатор курьера, если он уже известен
 * @param pickupAddress адрес отправления
 * @param deliveryAddress адрес доставки
 * @param pickupLatitude широта точки отправления
 * @param pickupLongitude долгота точки отправления
 * @param deliveryLatitude широта точки доставки
 * @param deliveryLongitude долгота точки доставки
 * @param price неотрицательная стоимость с точностью до двух знаков после запятой
 * @param currency трёхбуквенный код валюты в верхнем регистре, например {@code RUB}
 * @param description описание отправления
 */
public record CreateOrderRequest(
        @NotNull UUID customerId,
        UUID courierId,
        @NotBlank String pickupAddress,
        @NotBlank String deliveryAddress,
        @NotNull @Digits(integer = 3, fraction = 6) @DecimalMin("-90") @DecimalMax("90")
        BigDecimal pickupLatitude,
        @NotNull @Digits(integer = 3, fraction = 6) @DecimalMin("-180") @DecimalMax("180")
        BigDecimal pickupLongitude,
        @NotNull @Digits(integer = 3, fraction = 6) @DecimalMin("-90") @DecimalMax("90")
        BigDecimal deliveryLatitude,
        @NotNull @Digits(integer = 3, fraction = 6) @DecimalMin("-180") @DecimalMax("180")
        BigDecimal deliveryLongitude,
        @NotNull @PositiveOrZero @Digits(integer = 17, fraction = 2) BigDecimal price,
        @NotNull @Pattern(regexp = "[A-Z]{3}") String currency,
        @NotBlank String description) {
}
