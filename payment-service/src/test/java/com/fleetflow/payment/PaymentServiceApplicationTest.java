package com.fleetflow.payment;

import com.fleetflow.payment.entity.Payment;
import com.fleetflow.payment.enums.PaymentStatus;
import jakarta.persistence.EntityManagerFactory;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers
class PaymentServiceApplicationTest {

    @Container
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18.6-bookworm");

    @Test
    void reportsHealthyWithRealInfrastructure() throws Exception {
        try (var context = startApplication();
             var client = HttpClient.newHttpClient()) {
            int port = context.getEnvironment().getRequiredProperty("local.server.port", Integer.class);
            var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/actuator/health"))
                    .timeout(Duration.ofSeconds(10))
                    .build();

            var response = client.send(request, HttpResponse.BodyHandlers.ofString());

            assertEquals(200, response.statusCode(), response.body());
            assertTrue(response.body().contains("\"status\":\"UP\""), response.body());
        }
    }

    @Test
    void persistsPaymentWithItsInitialStatus() {
        var amount = new BigDecimal("125.50");
        var customerId = UUID.randomUUID();
        var payment = Payment.builder()
                .orderId(42L)
                .customerId(customerId)
                .currency("RUB")
                .amount(amount)
                .build();

        try (var context = startApplication()) {
            var factory = context.getBean(EntityManagerFactory.class);

            factory.runInTransaction(entityManager -> entityManager.persist(payment));
            assertNotNull(payment.getId());
            var saved = factory.callInTransaction(entityManager -> entityManager.find(Payment.class, payment.getId()));

            assertNotNull(saved);
            assertEquals(42L, saved.getOrderId());
            assertEquals(customerId, saved.getCustomerId());
            assertEquals("RUB", saved.getCurrency());
            assertEquals(amount, saved.getAmount());
            assertEquals(PaymentStatus.PENDING, saved.getPaymentStatus());
            assertNotNull(saved.getCreatedAt());
            assertNotNull(saved.getUpdatedAt());
            assertEquals(0L, saved.getVersion());
        }
    }

    private static ConfigurableApplicationContext startApplication() {
        return SpringApplication.run(PaymentServiceApplication.class,
                "--server.address=127.0.0.1",
                "--server.port=0",
                "--spring.datasource.url=" + POSTGRES.getJdbcUrl(),
                "--spring.datasource.username=" + POSTGRES.getUsername(),
                "--spring.datasource.password=" + POSTGRES.getPassword());
    }
}
