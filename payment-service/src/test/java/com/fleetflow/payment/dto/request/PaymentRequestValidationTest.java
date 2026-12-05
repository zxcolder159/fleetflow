package com.fleetflow.payment.dto.request;

import com.fleetflow.payment.enums.PaymentStatus;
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
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PaymentRequestValidationTest {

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
    @ValueSource(strings = {"0.00", "99999999999999999.99"})
    void acceptsPaymentAmountLimits(String amount) {
        var request = new CreatePaymentRequest(1L, UUID.randomUUID(), new BigDecimal(amount), "RUB");

        assertEquals(Set.of(), invalidFields(request));
    }

    @ParameterizedTest
    @ValueSource(strings = {"-0.01", "1.001", "100000000000000000.00"})
    void rejectsAmountsOutsideTheStorageContract(String amount) {
        var request = new CreatePaymentRequest(1L, UUID.randomUUID(), new BigDecimal(amount), "RUB");

        assertEquals(Set.of("amount"), invalidFields(request));
    }

    @Test
    void validatesRequiredFieldsAndCurrencyFormat() {
        assertEquals(Set.of("orderId", "customerId", "amount", "currency"),
                invalidFields(new CreatePaymentRequest(null, null, null, null)));
        assertEquals(Set.of("orderId", "currency"),
                invalidFields(new CreatePaymentRequest(0L, UUID.randomUUID(), BigDecimal.ONE, "rub")));
    }

    @Test
    void requiresTargetStatusAndAcceptsOmittedFailureReason() {
        assertEquals(Set.of("newStatus"), invalidFields(new UpdatePaymentStatusRequest(null, null)));
        assertEquals(Set.of(), invalidFields(new UpdatePaymentStatusRequest(PaymentStatus.COMPLETED, null)));
    }

    private static Set<String> invalidFields(Object request) {
        return validatorFactory.getValidator().validate(request).stream()
                .map(violation -> violation.getPropertyPath().toString())
                .collect(Collectors.toSet());
    }
}
