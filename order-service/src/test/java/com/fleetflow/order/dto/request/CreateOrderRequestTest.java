package com.fleetflow.order.dto.request;

import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CreateOrderRequestTest {

    private static ValidatorFactory validatorFactory;

    @BeforeAll
    static void createValidatorFactory() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
    }

    @AfterAll
    static void closeValidatorFactory() {
        validatorFactory.close();
    }

    @ParameterizedTest
    @CsvSource({
        "-90.000000, -180.000000, 90.000000, 180.000000, 0.00",
        "90.000000, 180.000000, -90.000000, -180.000000, 99999999999999999.99"
    })
    void acceptsCoordinateAndPriceLimits(
            BigDecimal pickupLatitude, BigDecimal pickupLongitude,
            BigDecimal deliveryLatitude, BigDecimal deliveryLongitude, BigDecimal price) {
        var request = new CreateOrderRequest(UUID.randomUUID(), null, "Склад", "Офис",
                pickupLatitude, pickupLongitude, deliveryLatitude, deliveryLongitude, price, "RUB", "Посылка");

        assertTrue(validatorFactory.getValidator().validate(request).isEmpty());
    }

    @Test
    void identifiesMissingFieldsAndValuesOutsideTheContract() {
        var request = new CreateOrderRequest(null, null, " ", "",
                new BigDecimal("-90.000001"), new BigDecimal("0.0000001"),
                null, new BigDecimal("180.000001"),
                new BigDecimal("100000000000000000.00"), "rub", "");

        Set<String> invalidFields = validatorFactory.getValidator().validate(request).stream()
                .map(violation -> violation.getPropertyPath().toString())
                .collect(Collectors.toSet());

        assertEquals(Set.of("customerId", "pickupAddress", "deliveryAddress", "pickupLatitude", "pickupLongitude",
                "deliveryLatitude", "deliveryLongitude", "price", "currency", "description"), invalidFields);
    }
}
