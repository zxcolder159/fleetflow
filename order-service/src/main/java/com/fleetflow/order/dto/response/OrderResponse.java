package com.fleetflow.order.dto.response;

import com.fleetflow.order.enums.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Представление текущего состояния заказа, которое возвращает REST API.
 *
 * @param id идентификатор заказа
 * @param customerId идентификатор клиента
 * @param courierId идентификатор курьера или {@code null}, если курьер ещё не указан
 * @param pickupAddress адрес отправления
 * @param deliveryAddress адрес доставки
 * @param pickupLatitude широта точки отправления в десятичных градусах
 * @param pickupLongitude долгота точки отправления в десятичных градусах
 * @param deliveryLatitude широта точки доставки в десятичных градусах
 * @param deliveryLongitude долгота точки доставки в десятичных градусах
 * @param price стоимость заказа
 * @param currency код валюты стоимости
 * @param description описание отправления
 * @param status текущий статус заказа
 * @param createdAt момент создания заказа
 * @param updatedAt момент последнего изменения заказа
 * @param version версия записи, используемая для обнаружения конкурирующих изменений
 */
public record OrderResponse(
        Long id,
        UUID customerId,
        UUID courierId,
        String pickupAddress,
        String deliveryAddress,
        BigDecimal pickupLatitude,
        BigDecimal pickupLongitude,
        BigDecimal deliveryLatitude,
        BigDecimal deliveryLongitude,
        BigDecimal price,
        String currency,
        String description,
        OrderStatus status,
        Instant createdAt,
        Instant updatedAt,
        Long version) {
}
