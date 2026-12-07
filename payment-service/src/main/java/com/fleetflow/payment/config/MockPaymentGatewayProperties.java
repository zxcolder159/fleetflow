package com.fleetflow.payment.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("payment.mock-gateway")
public record MockPaymentGatewayProperties(
        @Min(0) @Max(100) int successPercent,
        @Min(0) int minDelayMs,
        @Min(0) int maxDelayMs) {

    public MockPaymentGatewayProperties {
        if (minDelayMs > maxDelayMs) {
            throw new IllegalArgumentException("Minimum gateway delay must not exceed maximum delay");
        }
    }
}
