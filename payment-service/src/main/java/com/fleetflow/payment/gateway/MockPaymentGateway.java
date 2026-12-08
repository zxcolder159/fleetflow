package com.fleetflow.payment.gateway;

import com.fleetflow.payment.config.MockPaymentGatewayProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.concurrent.ThreadLocalRandom;

/** Имитирует задержку и ответ платёжного провайдера. */
@Component
@RequiredArgsConstructor
public class MockPaymentGateway {

    private final MockPaymentGatewayProperties properties;

    public boolean charge(MockPaymentOutcome outcome) throws InterruptedException {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        long delayMs = random.nextLong(properties.minDelayMs(), (long) properties.maxDelayMs() + 1);
        Thread.sleep(delayMs);

        return switch (outcome) {
            case SUCCESS -> true;
            case DECLINED -> false;
            case RANDOM -> random.nextInt(100) < properties.successPercent();
        };
    }
}
