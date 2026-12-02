package com.fleetflow.order.service;

import com.fleetflow.order.dto.response.OrderStatusHistoryResponse;
import com.fleetflow.order.entity.Order;
import com.fleetflow.order.enums.OrderStatus;
import com.fleetflow.order.exception.ResourseNotFoundException;
import com.fleetflow.order.mapper.OrderStatusHistoryMapper;
import com.fleetflow.order.repository.OrderStatusHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class OrderStatusHistoryService {

    private final OrderStatusHistoryRepository orderStatusHistoryRepository;
    private final OrderStatusHistoryMapper orderStatusHistoryMapper;

    @Transactional
    void saveHistory(Order order, OrderStatus previousStatus, OrderStatus newStatus, String reason) {
        String historyReason = reason != null && !reason.isBlank() ? reason : "Status updated to " + newStatus;
        orderStatusHistoryRepository.save(orderStatusHistoryMapper.toEntity(order, previousStatus, newStatus, historyReason));
    }

    @Transactional(readOnly = true)
    public List<OrderStatusHistoryResponse> getHistoryByOrderId(Long orderId) {
        return orderStatusHistoryMapper.toResponses(
                orderStatusHistoryRepository.findAllByOrder_IdOrderByCreatedAtAscIdAsc(orderId));
    }

    @Transactional(readOnly = true)
    public OrderStatusHistoryResponse getLatestHistoryByOrderId(Long orderId) {
        return orderStatusHistoryRepository.findFirstByOrder_IdOrderByCreatedAtDescIdDesc(orderId)
                .map(orderStatusHistoryMapper::toResponse)
                .orElseThrow(() -> new ResourseNotFoundException("No status history for order with id: " + orderId));
    }
}
