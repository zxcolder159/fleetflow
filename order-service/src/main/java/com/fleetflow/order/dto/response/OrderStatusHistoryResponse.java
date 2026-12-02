package com.fleetflow.order.dto.response;

import com.fleetflow.order.enums.OrderStatus;

import java.time.Instant;
import java.util.UUID;

public record OrderStatusHistoryResponse(
        UUID id,
        Long orderId,
        OrderStatus previousStatus,
        OrderStatus newStatus,
        String reason,
        Instant createdAt) {
}
