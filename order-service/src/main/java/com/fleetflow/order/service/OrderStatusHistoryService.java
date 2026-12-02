package com.fleetflow.order.service;

import com.fleetflow.order.dto.response.OrderStatusHistoryResponse;
import com.fleetflow.order.entity.Order;
import com.fleetflow.order.entity.OrderStatusHistory;
import com.fleetflow.order.enums.OrderStatus;
import com.fleetflow.order.exception.ResourceNotFoundException;
import com.fleetflow.order.mapper.OrderStatusHistoryMapper;
import com.fleetflow.order.repository.OrderRepository;
import com.fleetflow.order.repository.OrderStatusHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class OrderStatusHistoryService {

    private final OrderRepository orderRepository;
    private final OrderStatusHistoryRepository orderStatusHistoryRepository;
    private final OrderStatusHistoryMapper orderStatusHistoryMapper;

    @Transactional
    void saveHistory(Order order, OrderStatus previousStatus, OrderStatus newStatus, String reason) {
        String historyReason = reason != null && !reason.isBlank() ? reason : "Status updated to " + newStatus;
        orderStatusHistoryRepository.save(orderStatusHistoryMapper.toEntity(order, previousStatus, newStatus, historyReason));
    }

    @Transactional(readOnly = true)
    public List<OrderStatusHistoryResponse> getHistoryByOrderId(Long orderId) {
        List<OrderStatusHistory> history = orderStatusHistoryRepository.findAllByOrder_IdOrderByCreatedAtAscIdAsc(orderId);
        if (history.isEmpty() && !orderRepository.existsById(orderId)) {
            throw new ResourceNotFoundException("Order with id " + orderId + " does not exist");
        }
        return orderStatusHistoryMapper.toResponses(history);
    }

    @Transactional(readOnly = true)
    public OrderStatusHistoryResponse getLatestHistoryByOrderId(Long orderId) {
        return orderStatusHistoryRepository.findFirstByOrder_IdOrderByCreatedAtDescIdDesc(orderId)
                .map(orderStatusHistoryMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("No status history for order with id " + orderId));
    }
}
