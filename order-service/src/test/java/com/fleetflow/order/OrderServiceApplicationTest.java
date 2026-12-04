package com.fleetflow.order;

import com.fleetflow.order.dto.request.CreateOrderRequest;
import com.fleetflow.order.dto.request.UpdateOrderStatusRequest;
import com.fleetflow.order.dto.response.OrderStatusHistoryResponse;
import com.fleetflow.order.enums.OrderStatus;
import com.fleetflow.order.exception.ResourceNotFoundException;
import com.fleetflow.order.mapper.OrderMapper;
import com.fleetflow.order.repository.OrderRepository;
import com.fleetflow.order.service.OrderService;
import com.fleetflow.order.service.OrderStatusHistoryService;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers
class OrderServiceApplicationTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();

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
            assertEquals(1, allOrders.getNumberOfElements());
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

            assertThrows(ResourceNotFoundException.class, () -> historyService.getHistoryByOrderId(Long.MAX_VALUE));
            assertThrows(ResourceNotFoundException.class, () -> historyService.getLatestHistoryByOrderId(Long.MAX_VALUE));
        }
    }

    @Test
    void createsFiltersAndCancelsOrdersThroughRest() throws Exception {
        try (var context = startOrderService(); var client = HttpClient.newHttpClient()) {
            int port = context.getEnvironment().getRequiredProperty("local.server.port", Integer.class);
            String ordersUrl = "http://127.0.0.1:" + port + "/api/v1/orders";
            UUID customerId = UUID.randomUUID();
            String orderJson = """
                    {
                        "id": 9000,
                        "status": "PAID",
                        "customerId": "%s",
                        "pickupAddress": "Warehouse",
                        "deliveryAddress": "Office",
                        "pickupLatitude": 55.030201,
                        "pickupLongitude": 82.9204,
                        "deliveryLatitude": 55.0322,
                        "deliveryLongitude": 82.9333,
                        "price": 250.00,
                        "currency": "RUB",
                        "description": "Parcel"
                    }
                    """.formatted(customerId);

            var created = send(client, "POST", ordersUrl, orderJson);
            assertEquals(201, created.statusCode(), created.body());
            JsonNode order = JSON.readTree(created.body());
            long orderId = order.get("id").asLong();
            String orderUrl = ordersUrl + "/" + orderId;
            assertNotEquals(9000L, orderId);
            assertEquals("CREATED", order.get("status").asString());
            assertEquals(orderUrl, created.headers().firstValue("Location").orElseThrow());

            var secondCreated = send(client, "POST", ordersUrl, orderJson);
            assertEquals(201, secondCreated.statusCode(), secondCreated.body());
            long secondId = JSON.readTree(secondCreated.body()).get("id").asLong();
            assertTrue(secondId > orderId);
            assertEquals(400, send(client, "POST", ordersUrl, "{}").statusCode());
            assertEquals(400, send(client, "POST", ordersUrl, orderJson.replace("55.030201", "90.000001")).statusCode());
            assertEquals(400, send(client, "POST", ordersUrl, orderJson.replace("250.00", "250.001")).statusCode());
            assertEquals(400, send(client, "POST", ordersUrl, orderJson.replace("250.00", "-1")).statusCode());

            var filtered = send(client, "GET", ordersUrl + "/status/CREATED", null);
            assertEquals(200, filtered.statusCode(), filtered.body());
            assertTrue(JSON.readTree(filtered.body()).get("content").valueStream()
                    .anyMatch(item -> item.get("id").asLong() == orderId));
            assertEquals(400, send(client, "GET", ordersUrl + "/status/UNKNOWN", null).statusCode());

            String customerUrl = ordersUrl + "/customer/" + customerId;
            var firstPage = send(client, "GET", customerUrl + "?size=1", null);
            var secondPage = send(client, "GET", customerUrl + "?size=1&page=1&sort=price,desc", null);
            assertPage(firstPage, orderId, 0);
            assertPage(secondPage, secondId, 1);
            var invalidSort = send(client, "GET", ordersUrl + "?sort=doesNotExist", null);
            assertEquals(400, invalidSort.statusCode(), invalidSort.body());
            assertEquals("INVALID_SORT", JSON.readTree(invalidSort.body()).get("code").asString());

            String cancelUrl = orderUrl + "/cancel";
            String excessiveReason = JSON.createObjectNode().put("reason", "x".repeat(1001)).toString();
            assertEquals(400, send(client, "PATCH", cancelUrl, excessiveReason).statusCode());
            String reason = "Тестовая отмена через Postman";
            var cancelled = send(client, "PATCH", cancelUrl, """
                    {"newStatus":"PAID","reason":"%s"}
                    """.formatted(reason));
            assertEquals(200, cancelled.statusCode(), cancelled.body());
            JsonNode cancelledOrder = JSON.readTree(cancelled.body());
            assertEquals("CANCELLED", cancelledOrder.get("status").asString());
            var repeated = send(client, "PATCH", cancelUrl, null);
            assertEquals(200, repeated.statusCode(), repeated.body());
            assertEquals(cancelledOrder.get("version"), JSON.readTree(repeated.body()).get("version"));

            var history = send(client, "GET", orderUrl + "/history", null);
            assertEquals(200, history.statusCode(), history.body());
            var historyType = MediaType.parseMediaType(history.headers().firstValue("Content-Type").orElseThrow());
            assertEquals(StandardCharsets.UTF_8, historyType.getCharset());
            JsonNode entries = JSON.readTree(history.body());
            assertEquals(2, entries.size());
            assertEquals(reason, entries.get(1).get("reason").asString());
            var latest = send(client, "GET", orderUrl + "/history/latest", null);
            assertEquals(200, latest.statusCode(), latest.body());
            JsonNode lastStatus = JSON.readTree(latest.body());
            assertEquals("CANCELLED", lastStatus.get("newStatus").asString());
            assertEquals(reason, lastStatus.get("reason").asString());

            var service = context.getBean(OrderService.class);
            service.updateOrderStatus(secondId, new UpdateOrderStatusRequest(OrderStatus.PAID, null));
            service.updateOrderStatus(secondId, new UpdateOrderStatusRequest(OrderStatus.COURIER_ASSIGNED, null));
            service.updateOrderStatus(secondId, new UpdateOrderStatusRequest(OrderStatus.PICKED_UP, null));
            assertEquals(409, send(client, "PATCH", ordersUrl + "/" + secondId + "/cancel", null).statusCode());
            assertEquals(OrderStatus.PICKED_UP, service.getOrderById(secondId).status());

            String missing = ordersUrl + "/" + Long.MAX_VALUE;
            assertEquals(404, send(client, "GET", missing, null).statusCode());
            assertEquals(404, send(client, "GET", missing + "/history", null).statusCode());
            assertEquals(404, send(client, "GET", missing + "/history/latest", null).statusCode());
            assertEquals(404, send(client, "PATCH", missing + "/cancel", null).statusCode());
        }
    }

    @Test
    void rollsBackTheStatusAndHistoryOfAStaleUpdate() {
        try (var context = startOrderService()) {
            var orders = context.getBean(OrderService.class);
            var history = context.getBean(OrderStatusHistoryService.class);
            var repository = context.getBean(OrderRepository.class);
            var transactionManager = context.getBean(PlatformTransactionManager.class);
            var staleTransaction = new TransactionTemplate(transactionManager);
            var concurrentTransaction = new TransactionTemplate(transactionManager);
            concurrentTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
            var order = orders.createOrder(newOrderRequest());

            assertThrows(OptimisticLockingFailureException.class,
                    () -> staleTransaction.executeWithoutResult(ignored -> {
                        var snapshot = repository.getOrderById(order.id()).orElseThrow();
                        assertEquals(OrderStatus.CREATED, snapshot.getStatus());

                        // Отдельная транзакция фиксирует изменение после чтения исходной версии.
                        concurrentTransaction.executeWithoutResult(other -> orders.updateOrderStatus(order.id(),
                                new UpdateOrderStatusRequest(OrderStatus.PAYMENT_FAILED, "Payment declined")));
                        orders.cancelOrder(order.id(), "Cancellation based on an outdated version");
                    }));

            var persisted = orders.getOrderById(order.id());
            assertEquals(OrderStatus.PAYMENT_FAILED, persisted.status());
            assertEquals(order.version() + 1, persisted.version());
            assertEquals(List.of(OrderStatus.CREATED, OrderStatus.PAYMENT_FAILED),
                    history.getHistoryByOrderId(order.id()).stream()
                            .map(OrderStatusHistoryResponse::newStatus)
                            .toList());
        }
    }

    @Test
    void returnsEmptyHistoryForAnExistingOrderWithoutEntries() {
        try (var context = startOrderService()) {
            var repository = context.getBean(OrderRepository.class);
            var mapper = context.getBean(OrderMapper.class);
            var history = context.getBean(OrderStatusHistoryService.class);
            var order = repository.saveAndFlush(mapper.toEntity(newOrderRequest()));

            assertTrue(history.getHistoryByOrderId(order.getId()).isEmpty());
            assertThrows(ResourceNotFoundException.class, () -> history.getLatestHistoryByOrderId(order.getId()));
        }
    }

    @Test
    void upgradesExistingOrdersWithoutSilentlyRounding() throws SQLException {
        var flyway = Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .schemas("order_upgrade_test");
        flyway.target("3").load().migrate();

        try (var connection = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())) {
            connection.setSchema("order_upgrade_test");
            try (var insert = connection.prepareStatement("""
                    INSERT INTO orders (id, customer_id, pickup_address, delivery_address, pickup_latitude,
                        pickup_longitude, delivery_latitude, delivery_longitude, price, currency, description,
                        created_at, updated_at, version)
                    VALUES (1, ?, 'Warehouse', 'Office', 55.030201, 82.92, 55.03, 82.93, 250.001,
                        'RUB', 'Parcel', now(), now(), 0)
                    """)) {
                insert.setObject(1, UUID.randomUUID());
                insert.executeUpdate();
            }

            var upgrade = flyway.target("4").load();
            assertThrows(FlywayException.class, upgrade::migrate);

            try (var statement = connection.createStatement()) {
                try (var row = statement.executeQuery("SELECT price FROM orders WHERE id = 1")) {
                    assertTrue(row.next());
                    assertEquals(new BigDecimal("250.001"), row.getBigDecimal("price"));
                }

                statement.executeUpdate("UPDATE orders SET price = 250.00 WHERE id = 1");
                assertEquals(1, upgrade.migrate().migrationsExecuted);
                try (var row = statement.executeQuery("SELECT price, pickup_latitude, status FROM orders WHERE id = 1")) {
                    assertTrue(row.next());
                    assertEquals(new BigDecimal("250.00"), row.getBigDecimal("price"));
                    assertEquals(new BigDecimal("55.030201"), row.getBigDecimal("pickup_latitude"));
                    assertEquals("CREATED", row.getString("status"));
                }
                assertEquals("23514", assertThrows(SQLException.class,
                        () -> statement.executeUpdate("UPDATE orders SET pickup_latitude = 91 WHERE id = 1"))
                        .getSQLState());
            }
        }
    }

    private void assertPage(HttpResponse<String> response, long expectedId, int pageNumber) {
        assertEquals(200, response.statusCode(), response.body());
        JsonNode page = JSON.readTree(response.body());
        assertEquals(1, page.get("content").size());
        assertEquals(expectedId, page.get("content").get(0).get("id").asLong());
        assertEquals(pageNumber, page.get("page").get("number").asInt());
        assertEquals(2, page.get("page").get("totalElements").asInt());
    }

    private HttpResponse<String> send(HttpClient client, String method, String url, String json) throws Exception {
        var request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10));
        if (json == null) {
            request.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            request.header("Content-Type", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(json));
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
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
