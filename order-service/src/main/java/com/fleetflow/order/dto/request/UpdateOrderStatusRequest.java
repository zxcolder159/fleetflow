package com.fleetflow.order.dto.request;

import com.fleetflow.order.enums.OrderStatus;

/**
 * Данные для внутренней операции смены статуса заказа.
 *
 * @param newStatus целевой статус, проверяемый по правилам жизненного цикла
 * @param reason необязательная причина изменения для истории
 */
public record UpdateOrderStatusRequest(OrderStatus newStatus, String reason) {
}
