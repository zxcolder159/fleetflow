package com.fleetflow.payment.gateway;

import com.fleetflow.payment.config.MockPaymentGatewayProperties;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MockPaymentGatewayTest {

    @ParameterizedTest
    @CsvSource({"0, false", "100, true"})
    void appliesProbabilityOnlyToRandomOutcome(int percent, boolean expected) throws InterruptedException {
        var gateway = new MockPaymentGateway(new MockPaymentGatewayProperties(percent, 0, 0));

        assertTrue(gateway.charge(MockPaymentOutcome.SUCCESS));
        assertFalse(gateway.charge(MockPaymentOutcome.DECLINED));
        assertEquals(expected, gateway.charge(MockPaymentOutcome.RANDOM));
    }
}
