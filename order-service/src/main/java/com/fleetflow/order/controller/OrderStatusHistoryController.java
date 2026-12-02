package com.fleetflow.order.controller;

import com.fleetflow.order.dto.response.OrderStatusHistoryResponse;
import com.fleetflow.order.service.OrderStatusHistoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/orders/{orderId}/history")
@RequiredArgsConstructor
public class OrderStatusHistoryController {

    private final OrderStatusHistoryService orderStatusHistoryService;

    @GetMapping
    public List<OrderStatusHistoryResponse> getHistoryByOrderId(@PathVariable Long orderId) {
        return orderStatusHistoryService.getHistoryByOrderId(orderId);
    }

    @GetMapping("/latest")
    public OrderStatusHistoryResponse getLatestHistoryByOrderId(@PathVariable Long orderId) {
        return orderStatusHistoryService.getLatestHistoryByOrderId(orderId);
    }
}
