package com.fleetflow.payment;

import com.fleetflow.payment.config.PaymentAsyncConfiguration;
import com.fleetflow.payment.dto.request.CreatePaymentRequest;
import com.fleetflow.payment.dto.response.PaymentResponse;
import com.fleetflow.payment.entity.Payment;
import com.fleetflow.payment.enums.PaymentStatus;
import com.fleetflow.payment.gateway.MockPaymentGateway;
import com.fleetflow.payment.gateway.MockPaymentOutcome;
import com.fleetflow.payment.mapper.PaymentMapper;
import com.fleetflow.payment.repository.PaymentRepository;
import com.fleetflow.payment.service.PaymentService;
import jakarta.persistence.EntityManagerFactory;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.SQLException;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.BeanDefinitionRegistry;
import org.springframework.beans.factory.support.RootBeanDefinition;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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

    @Test
    void acceptsOnlyOneConcurrentRequestAndReleasesTheTransactionBeforeCallingTheGateway() throws Exception {
        var gateway = mock(MockPaymentGateway.class);
        var gatewayStarted = new CountDownLatch(1);
        var gatewayMayFinish = new CountDownLatch(1);
        var gatewayTransactionActive = new AtomicBoolean(true);
        when(gateway.charge(MockPaymentOutcome.SUCCESS)).thenAnswer(invocation -> {
            gatewayTransactionActive.set(TransactionSynchronizationManager.isActualTransactionActive());
            gatewayStarted.countDown();
            if (!gatewayMayFinish.await(10, SECONDS)) {
                throw new IllegalStateException("Timed out waiting to release the payment gateway");
            }
            return true;
        });

        try (var context = startApplication(gateway); var client = HttpClient.newHttpClient()) {
            var service = context.getBean(PaymentService.class);
            var payment = service.createPayment(new CreatePaymentRequest(84L, UUID.randomUUID(), BigDecimal.ONE, "RUB"));
            int port = context.getEnvironment().getRequiredProperty("local.server.port", Integer.class);
            var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1/payments/"
                            + payment.id() + "/process"))
                    .timeout(Duration.ofSeconds(5))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString("{\"outcome\":\"SUCCESS\"}"))
                    .build();

            try {
                var first = client.sendAsync(request, HttpResponse.BodyHandlers.ofString());
                var second = client.sendAsync(request, HttpResponse.BodyHandlers.ofString());
                var statuses = Stream.of(first.get(5, SECONDS), second.get(5, SECONDS))
                        .map(HttpResponse::statusCode)
                        .sorted()
                        .toList();

                assertEquals(List.of(202, 409), statuses);
                assertTrue(gatewayStarted.await(5, SECONDS));
                assertFalse(gatewayTransactionActive.get());
                assertEquals(PaymentStatus.PROCESSING, service.getPaymentById(payment.id()).paymentStatus());
            } finally {
                gatewayMayFinish.countDown();
            }

            awaitStatus(service, payment.id(), PaymentStatus.COMPLETED);
            verify(gateway).charge(MockPaymentOutcome.SUCCESS);
            assertEquals(PaymentStatus.REFUNDED, service.refundPayment(payment.id()).paymentStatus());
        }
    }

    @Test
    void recordsTheReasonWhenTheGatewayDeclinesOrTheExecutorRejectsTheTask() throws Exception {
        try (var context = startApplication()) {
            var service = context.getBean(PaymentService.class);
            var customerId = UUID.randomUUID();
            var declined = service.createPayment(new CreatePaymentRequest(85L, customerId, BigDecimal.ONE, "RUB"));
            assertEquals(PaymentStatus.PROCESSING,
                    service.processPayment(declined.id(), MockPaymentOutcome.DECLINED).paymentStatus());
            assertEquals("Payment declined by the mock gateway",
                    awaitStatus(service, declined.id(), PaymentStatus.FAILED).failureReason());

            var rejected = service.createPayment(new CreatePaymentRequest(86L, customerId, BigDecimal.ONE, "RUB"));
            var executor = context.getBean(PaymentAsyncConfiguration.PAYMENT_EXECUTOR, ThreadPoolTaskExecutor.class);
            executor.getThreadPoolExecutor().shutdown();

            assertThrows(TaskRejectedException.class,
                    () -> service.processPayment(rejected.id(), MockPaymentOutcome.SUCCESS));
            var failed = service.getPaymentById(rejected.id());
            assertEquals(PaymentStatus.FAILED, failed.paymentStatus());
            assertEquals("Payment processor is unavailable", failed.failureReason());
        }
    }

    private static PaymentResponse awaitStatus(PaymentService service, UUID id, PaymentStatus expected)
            throws InterruptedException {
        long deadline = System.nanoTime() + SECONDS.toNanos(5);
        PaymentResponse payment = service.getPaymentById(id);
        while (payment.paymentStatus() != expected && System.nanoTime() < deadline) {
            Thread.sleep(20);
            payment = service.getPaymentById(id);
        }
        assertEquals(expected, payment.paymentStatus());
        return payment;
    }

    private static ConfigurableApplicationContext startApplication() {
        return startApplication(null);
    }

    private static ConfigurableApplicationContext startApplication(MockPaymentGateway gateway) {
        var application = new SpringApplication(PaymentServiceApplication.class);
        if (gateway != null) {
            application.addInitializers(context -> {
                var definition = new RootBeanDefinition(MockPaymentGateway.class, () -> gateway);
                definition.setPrimary(true);
                var registry = (BeanDefinitionRegistry) context.getBeanFactory();
                registry.registerBeanDefinition("testPaymentGateway", definition);
            });
        }
        return application.run(
                "--server.address=127.0.0.1",
                "--server.port=0",
                "--spring.datasource.url=" + POSTGRES.getJdbcUrl(),
                "--spring.datasource.username=" + POSTGRES.getUsername(),
                "--spring.datasource.password=" + POSTGRES.getPassword(),
                "--payment.mock-gateway.min-delay-ms=0",
                "--payment.mock-gateway.max-delay-ms=0");
    }
}
