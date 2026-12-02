package com.fleetflow.order.dto.response;

import com.fleetflow.order.enums.OrderStatus;

import java.time.Instant;
import java.util.UUID;

/**
 * Запись о создании заказа или изменении его статуса.
 *
 * @param id идентификатор записи истории
 * @param orderId идентификатор заказа
 * @param previousStatus прежний статус или {@code null} для записи о создании
 * @param newStatus статус после изменения
 * @param reason сохранённая причина изменения
 * @param createdAt момент формирования записи
 */
public record OrderStatusHistoryResponse(
        UUID id,
        Long orderId,
        OrderStatus previousStatus,
        OrderStatus newStatus,
        String reason,
        Instant createdAt) {
}
