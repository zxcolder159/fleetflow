package com.fleetflow.order;

import com.fleetflow.order.entity.Order;
import com.fleetflow.order.entity.OrderStatusHistory;
import com.fleetflow.order.enums.OrderStatus;
import com.fleetflow.order.exception.ResourseNotFoundException;
import com.fleetflow.order.service.OrderService;
import com.fleetflow.order.service.OrderStatusHistoryService;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers
class OrderServiceApplicationTest {

    @Container
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18.6-bookworm");

    @Container
    private static final GenericContainer<?> REDIS = new GenericContainer<>("redis:8.10.3-alpine")
            .withExposedPorts(6379);

    @Test
    void reportsHealthyWithRealInfrastructure() throws Exception {
        try (var context = startOrderService(); var client = HttpClient.newHttpClient()) {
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
    void recordsAndReadsStatusHistoryForTheRequestedOrder() {
        try (var context = startOrderService()) {
            var orders = context.getBean(OrderService.class);
            var historyService = context.getBean(OrderStatusHistoryService.class);

            var order = orders.createOrder(newOrder());
            var otherOrder = orders.createOrder(newOrder());
            orders.updateOrderStatus(order.getId(), OrderStatus.PAID, " ");
            orders.updateOrderStatus(otherOrder.getId(), OrderStatus.CANCELLED, "Customer cancelled");

            var history = historyService.getHistoryByOrderId(order.getId());
            assertEquals(List.of(OrderStatus.CREATED, OrderStatus.PAID),
                    history.stream().map(OrderStatusHistory::getNewStatus).toList());
            assertNull(history.getFirst().getPreviousStatus());
            assertEquals(OrderStatus.CREATED, history.getLast().getPreviousStatus());
            assertEquals("Status updated to PAID", history.getLast().getReason());
            assertEquals(history.getLast().getId(), historyService.getLatestHistoryByOrderId(order.getId()).getId());

            assertTrue(historyService.getHistoryByOrderId(Long.MAX_VALUE).isEmpty());
            assertThrows(ResourseNotFoundException.class, () -> historyService.getLatestHistoryByOrderId(Long.MAX_VALUE));
        }
    }

    private ConfigurableApplicationContext startOrderService() {
        return SpringApplication.run(OrderServiceApplication.class,
                "--server.address=127.0.0.1",
                "--server.port=0",
                "--spring.datasource.url=" + POSTGRES.getJdbcUrl(),
                "--spring.datasource.username=" + POSTGRES.getUsername(),
                "--spring.datasource.password=" + POSTGRES.getPassword(),
                "--spring.data.redis.host=" + REDIS.getHost(),
                "--spring.data.redis.port=" + REDIS.getFirstMappedPort());
    }

    private Order newOrder() {
        return Order.builder()
                .customerId(UUID.randomUUID())
                .pickupAddress("Warehouse")
                .deliveryAddress("Office")
                .pickupLatitude(new BigDecimal("55.0302"))
                .pickupLongitude(new BigDecimal("82.9204"))
                .deliveryLatitude(new BigDecimal("55.0322"))
                .deliveryLongitude(new BigDecimal("82.9333"))
                .price(new BigDecimal("250.00"))
                .currency("RUB")
                .description("Parcel")
                .build();
    }
}
