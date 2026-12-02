package com.fleetflow.order.service;

import com.fleetflow.order.entity.Order;
import com.fleetflow.order.entity.OrderStatusHistory;
import com.fleetflow.order.enums.OrderStatus;
import com.fleetflow.order.exception.ResourseNotFoundException;
import com.fleetflow.order.repository.OrderStatusHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class OrderStatusHistoryService {

    private final OrderStatusHistoryRepository orderStatusHistoryRepository;

    @Transactional
    public OrderStatusHistory saveHistory(
        Order order,
        OrderStatus previousStatus,
        OrderStatus newStatus,
        String reason) {
        OrderStatusHistory history = OrderStatusHistory.builder()
            .order(order)
            .previousStatus(previousStatus)
            .newStatus(newStatus)
            .reason(reason != null && !reason.isBlank() ? reason : "Status updated to " + newStatus)
            .build();
        return orderStatusHistoryRepository.save(history);
    }

    @Transactional(readOnly = true)
    public List<OrderStatusHistory> getHistoryByOrderId(Long orderId) {
        return orderStatusHistoryRepository.findAllByOrder_IdOrderByCreatedAtAscIdAsc(orderId);
    }

    @Transactional(readOnly = true)
    public OrderStatusHistory getLatestHistoryByOrderId(Long orderId) {
        return orderStatusHistoryRepository.findFirstByOrder_IdOrderByCreatedAtDescIdDesc(orderId)
            .orElseThrow(() -> new ResourseNotFoundException("No status history for order with id: " + orderId));
    }
}
