package com.fleetflow.order.dto.response;

import com.fleetflow.order.enums.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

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
