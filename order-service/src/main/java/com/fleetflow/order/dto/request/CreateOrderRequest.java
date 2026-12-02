package com.fleetflow.order.dto.request;

import java.math.BigDecimal;
import java.util.UUID;

public record CreateOrderRequest(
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
        String description) {
}
