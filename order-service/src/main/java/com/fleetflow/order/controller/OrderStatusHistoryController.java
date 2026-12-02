package com.fleetflow.order.controller;

import com.fleetflow.order.dto.response.OrderStatusHistoryResponse;
import com.fleetflow.order.service.OrderStatusHistoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST API истории статусов отдельного заказа.
 */
@RestController
@RequestMapping("/api/v1/orders/{orderId}/history")
@RequiredArgsConstructor
public class OrderStatusHistoryController {

    private final OrderStatusHistoryService orderStatusHistoryService;

    /**
     * Возвращает записи истории от первой к последней.
     *
     * @param orderId идентификатор заказа
     * @return список изменений статуса
     */
    @GetMapping
    public List<OrderStatusHistoryResponse> getHistoryByOrderId(@PathVariable Long orderId) {
        return orderStatusHistoryService.getHistoryByOrderId(orderId);
    }

    /**
     * Возвращает последнюю запись. При отсутствии записей API отвечает {@code 404 Not Found}.
     *
     * @param orderId идентификатор заказа
     * @return последнее изменение статуса
     */
    @GetMapping("/latest")
    public OrderStatusHistoryResponse getLatestHistoryByOrderId(@PathVariable Long orderId) {
        return orderStatusHistoryService.getLatestHistoryByOrderId(orderId);
    }
}
