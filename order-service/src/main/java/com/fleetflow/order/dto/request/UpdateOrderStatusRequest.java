package com.fleetflow.order.dto.request;

import com.fleetflow.order.enums.OrderStatus;

public record UpdateOrderStatusRequest(OrderStatus newStatus, String reason) {
}
