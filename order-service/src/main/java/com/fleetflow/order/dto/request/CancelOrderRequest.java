package com.fleetflow.order.dto.request;

import jakarta.validation.constraints.Size;

/**
 * Данные для отмены заказа. Целевой статус определяет операция отмены.
 *
 * @param reason необязательная причина длиной до 1000 символов. Для пустого значения
 *               сервис запишет причину по умолчанию
 */
public record CancelOrderRequest(@Size(max = 1000) String reason) {
}
