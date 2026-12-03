package com.fleetflow.order.controller;

import com.fleetflow.order.exception.InvalidOrderStateException;
import com.fleetflow.order.exception.ResourceNotFoundException;
import com.fleetflow.order.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

class GlobalExceptionHandlerTest {

    private static final String ORDERS = "/api/v1/orders";
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final OrderService orders = mock(OrderService.class);
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(new OrderController(orders))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void describesTheMissingOrder() throws Exception {
        when(orders.getOrderById(42L)).thenThrow(new ResourceNotFoundException("Order with id 42 does not exist"));

        JsonNode problem = assertProblem(mvc.perform(get(ORDERS + "/42")).andReturn().getResponse(),
                404, "RESOURCE_NOT_FOUND");
        assertEquals("Order with id 42 does not exist", problem.get("detail").asString());
    }

    @Test
    void distinguishesConflictsWithStateAndVersion() throws Exception {
        when(orders.cancelOrder(41L, null)).thenThrow(new InvalidOrderStateException("Cannot cancel a delivered order"));
        when(orders.cancelOrder(42L, null)).thenThrow(new OptimisticLockingFailureException("Simulated database error"));

        assertProblem(mvc.perform(patch(ORDERS + "/41/cancel")).andReturn().getResponse(),
                409, "INVALID_ORDER_STATE");
        var response = mvc.perform(patch(ORDERS + "/42/cancel")).andReturn().getResponse();
        assertProblem(response, 409, "CONCURRENT_UPDATE");
        assertFalse(response.getContentAsString().contains("Simulated database error"));
    }

    @Test
    void reportsValidationFieldsWithoutRejectedValues() throws Exception {
        String rejectedReason = "rejected-value".repeat(100);
        var response = mvc.perform(patch(ORDERS + "/42/cancel")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON.createObjectNode().put("reason", rejectedReason).toString()))
                .andReturn().getResponse();

        JsonNode errors = assertProblem(response, 400, "VALIDATION_FAILED").get("errors");
        assertEquals(1, errors.size());
        assertEquals("reason", errors.get(0).get("field").asString());
        assertFalse(errors.get(0).get("message").asString().isBlank());
        assertFalse(response.getContentAsString().contains(rejectedReason));
    }

    @Test
    void describesMalformedJsonAndInvalidPathParameters() throws Exception {
        var malformed = mvc.perform(post(ORDERS).contentType(MediaType.APPLICATION_JSON).content("{"))
                .andReturn().getResponse();
        assertProblem(malformed, 400, "MALFORMED_REQUEST");

        var invalidId = mvc.perform(get(ORDERS + "/not-a-number")).andReturn().getResponse();
        JsonNode problem = assertProblem(invalidId, 400, "INVALID_PARAMETER");
        assertEquals("id", problem.get("parameter").asString());
    }

    @Test
    void hidesInternalExceptionDetails() throws Exception {
        when(orders.getOrderById(42L)).thenThrow(new IllegalStateException("Simulated database error"));

        var response = mvc.perform(get(ORDERS + "/42")).andReturn().getResponse();
        JsonNode problem = assertProblem(response, 500, "INTERNAL_ERROR");
        assertEquals("An unexpected error occurred", problem.get("detail").asString());
        assertFalse(response.getContentAsString().contains("Simulated database error"));
    }

    @Test
    void preservesTheAllowHeaderForUnsupportedMethods() throws Exception {
        var response = mvc.perform(delete(ORDERS + "/42")).andReturn().getResponse();

        assertEquals(405, response.getStatus(), response.getContentAsString());
        assertEquals("GET", response.getHeader(HttpHeaders.ALLOW));
    }

    private JsonNode assertProblem(MockHttpServletResponse response, int status, String code) throws Exception {
        assertEquals(status, response.getStatus(), response.getContentAsString());
        assertNotNull(response.getContentType());
        assertTrue(MediaType.APPLICATION_PROBLEM_JSON.isCompatibleWith(
                MediaType.parseMediaType(response.getContentType())));
        JsonNode problem = JSON.readTree(response.getContentAsByteArray());
        assertEquals(status, problem.get("status").asInt());
        assertEquals(code, problem.get("code").asString());
        return problem;
    }
}
