package com.fleetflow.order.controller;

import com.fleetflow.order.dto.request.CancelOrderRequest;
import com.fleetflow.order.dto.request.CreateOrderRequest;
import com.fleetflow.order.dto.response.OrderResponse;
import com.fleetflow.order.enums.OrderStatus;
import com.fleetflow.order.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    public ResponseEntity<OrderResponse> createOrder(@Valid @RequestBody CreateOrderRequest request) {
        OrderResponse order = orderService.createOrder(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/{id}")
                .buildAndExpand(order.id())
                .toUri();
        return ResponseEntity.created(location).body(order);
    }

    @GetMapping("/{id}")
    public OrderResponse getOrderById(@PathVariable Long id) {
        return orderService.getOrderById(id);
    }

    @GetMapping
    public PagedModel<OrderResponse> getAllOrders(Pageable pageable) {
        return new PagedModel<>(orderService.getAllOrders(pageable));
    }

    @GetMapping("/customer/{customerId}")
    public PagedModel<OrderResponse> getOrdersByCustomerId(
            @PathVariable UUID customerId, Pageable pageable) {
        return new PagedModel<>(orderService.getOrdersByCustomerId(customerId, pageable));
    }

    @GetMapping("/status/{status}")
    public PagedModel<OrderResponse> getOrdersByStatus(@PathVariable OrderStatus status, Pageable pageable) {
        return new PagedModel<>(orderService.getOrdersByStatus(status, pageable));
    }

    @PatchMapping("/{id}/cancel")
    public OrderResponse cancelOrder(
            @PathVariable Long id, @Valid @RequestBody(required = false) CancelOrderRequest request) {
        return orderService.cancelOrder(id, request == null ? null : request.reason());
    }
}
