package com.fleetflow.payment;

import com.fleetflow.payment.dto.request.CreatePaymentRequest;
import com.fleetflow.payment.entity.Payment;
import com.fleetflow.payment.enums.PaymentStatus;
import com.fleetflow.payment.mapper.PaymentMapper;
import com.fleetflow.payment.repository.PaymentRepository;
import jakarta.persistence.EntityManagerFactory;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.SQLException;
import java.time.Duration;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.dao.DataIntegrityViolationException;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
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
    void mapsAndPersistsPaymentWithItsInitialStatus() {
        var amount = new BigDecimal("125.50");
        var customerId = UUID.randomUUID();
        var request = new CreatePaymentRequest(42L, customerId, amount, "RUB");

        try (var context = startApplication()) {
            var mapper = context.getBean(PaymentMapper.class);
            var factory = context.getBean(EntityManagerFactory.class);
            var payment = mapper.toEntity(request);

            factory.runInTransaction(entityManager -> entityManager.persist(payment));
            assertNotNull(payment.getId());
            var saved = factory.callInTransaction(entityManager -> entityManager.find(Payment.class, payment.getId()));

            assertNotNull(saved);
            var response = mapper.toResponse(saved);
            assertEquals(payment.getId(), response.id());
            assertEquals(request.orderId(), response.orderId());
            assertEquals(customerId, response.customerId());
            assertEquals(request.currency(), response.currency());
            assertEquals(amount, response.amount());
            assertEquals(PaymentStatus.PENDING, response.paymentStatus());
            assertNotNull(response.createdAt());
            assertNotNull(response.updatedAt());
            assertEquals(0L, response.version());
        }
    }

    @Test
    void allowsSeveralOrdersForOneCustomerAndRejectsDuplicateOrder() {
        try (var context = startApplication()) {
            var mapper = context.getBean(PaymentMapper.class);
            var repository = context.getBean(PaymentRepository.class);
            var customerId = UUID.randomUUID();
            var first = new CreatePaymentRequest(73L, customerId, BigDecimal.ONE, "RUB");
            var anotherOrder = new CreatePaymentRequest(74L, customerId, BigDecimal.ONE, "RUB");
            var duplicate = new CreatePaymentRequest(73L, UUID.randomUUID(), BigDecimal.ONE, "RUB");

            repository.saveAndFlush(mapper.toEntity(first));
            repository.saveAndFlush(mapper.toEntity(anotherOrder));

            var violation = assertThrows(DataIntegrityViolationException.class,
                    () -> repository.saveAndFlush(mapper.toEntity(duplicate)));
            var databaseError = assertInstanceOf(SQLException.class, violation.getMostSpecificCause());
            assertEquals("23505", databaseError.getSQLState());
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
