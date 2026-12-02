package com.fleetflow.order;

import com.fleetflow.order.dto.request.CreateOrderRequest;
import com.fleetflow.order.dto.request.UpdateOrderStatusRequest;
import com.fleetflow.order.dto.response.OrderStatusHistoryResponse;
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
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
    void recordsAndReadsStatusHistoryForTheRequestedOrder() throws Exception {
        try (var context = startOrderService(); var client = HttpClient.newHttpClient()) {
            var orders = context.getBean(OrderService.class);
            var historyService = context.getBean(OrderStatusHistoryService.class);

            var request = newOrderRequest();
            var order = orders.createOrder(request);
            var otherOrder = orders.createOrder(newOrderRequest());
            var updated = orders.updateOrderStatus(order.id(), new UpdateOrderStatusRequest(OrderStatus.PAID, " "));
            orders.updateOrderStatus(
                    otherOrder.id(), new UpdateOrderStatusRequest(OrderStatus.CANCELLED, "Customer cancelled"));

            assertEquals(request.customerId(), order.customerId());
            assertEquals(request.price(), order.price());
            assertEquals(OrderStatus.CREATED, order.status());
            assertNotNull(order.createdAt());
            assertNotNull(order.updatedAt());
            assertNotNull(order.version());
            assertEquals(OrderStatus.PAID, updated.status());
            assertTrue(updated.version() > order.version());
            assertEquals(updated.version(), orders.getOrderById(order.id()).version());

            int port = context.getEnvironment().getRequiredProperty("local.server.port", Integer.class);
            var getOrderRequest = HttpRequest.newBuilder(
                            URI.create("http://127.0.0.1:" + port + "/api/v1/orders/" + order.id()))
                    .timeout(Duration.ofSeconds(10))
                    .GET()
                    .build();
            var response = client.send(getOrderRequest, HttpResponse.BodyHandlers.ofString());
            assertEquals(200, response.statusCode(), response.body());
            assertTrue(response.body().contains(order.customerId().toString()), response.body());

            var firstPage = PageRequest.of(0, 1, Sort.by("id"));
            var allOrders = orders.getAllOrders(firstPage);
            assertTrue(allOrders.hasNext());
            assertEquals(order.id(), allOrders.getContent().getFirst().id());
            assertEquals(order.id(), orders.getOrdersByCustomerId(order.customerId(), firstPage).getContent().getFirst().id());
            assertEquals(order.id(), orders.getOrdersByStatus(OrderStatus.PAID, firstPage).getContent().getFirst().id());

            var history = historyService.getHistoryByOrderId(order.id());
            assertEquals(List.of(OrderStatus.CREATED, OrderStatus.PAID),
                    history.stream().map(OrderStatusHistoryResponse::newStatus).toList());
            assertNull(history.getFirst().previousStatus());
            assertEquals(OrderStatus.CREATED, history.getLast().previousStatus());
            assertEquals("Status updated to PAID", history.getLast().reason());
            assertEquals(order.id(), history.getLast().orderId());
            assertEquals(history.getLast(), historyService.getLatestHistoryByOrderId(order.id()));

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

    private CreateOrderRequest newOrderRequest() {
        return new CreateOrderRequest(
                UUID.randomUUID(),
                null,
                "Warehouse",
                "Office",
                new BigDecimal("55.0302"),
                new BigDecimal("82.9204"),
                new BigDecimal("55.0322"),
                new BigDecimal("82.9333"),
                new BigDecimal("250.00"),
                "RUB",
                "Parcel");
    }
}
