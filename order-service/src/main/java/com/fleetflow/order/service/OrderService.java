package com.fleetflow.order.service;

import com.fleetflow.order.entity.Order;
import com.fleetflow.order.entity.OrderStatusHistory;
import com.fleetflow.order.enums.OrderStatus;
import com.fleetflow.order.exception.InvalidOrderStateException;
import com.fleetflow.order.exception.ResourseNotFoundException;
import com.fleetflow.order.repository.OrderRepository;
import com.fleetflow.order.repository.OrderStatusHistoryRepository;
import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.aspectj.weaver.ast.Or;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.AccessDeniedException;
import java.util.UUID;

@RequiredArgsConstructor
@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderStatusHistoryRepository orderStatusHistoryRepository;

    @Transactional
    public Order createOrder(Order order) {
        order.setStatus(OrderStatus.CREATED);

        Order savedOrder = orderRepository.save(order);

        OrderStatusHistory history = OrderStatusHistory.builder()
            .order(savedOrder)
            .previousStatus(null)
            .newStatus(OrderStatus.CREATED)
            .reason("Order created")
            .build();

        orderStatusHistoryRepository.save(history);

        return savedOrder;
    }

    @Transactional(readOnly = true)
    public Order getOrderById(Long id) {
        return orderRepository.getOrderById(id).orElseThrow(
            () -> new ResourseNotFoundException
                ("Order with id:" + id + "does not exsist"));
    }

    @Transactional(readOnly = true)
    public Page<Order> getAllOrders(Pageable pageable) {
        return orderRepository.getAll(pageable);
    }

    @Transactional(readOnly = true)
    public Page<Order> getOrdersByCustomerId(UUID customerId, Pageable pageable) {
        return orderRepository.getOrdersByCustomerId(customerId, pageable);
    }

    @Transactional(readOnly = true)
    public Page<Order> getOrdersByStatus(OrderStatus status, Pageable pageable) {
        return orderRepository.getOrdersByStatus(status, pageable);
    }

    @Transactional
    public Order updateOrderStatus(Long id, OrderStatus newStatus, String reason) {
        Order order = getOrderById(id);
        OrderStatus previousStatus = order.getStatus();

        if (previousStatus == newStatus) {
            return order;
        }

        if (!previousStatus.canTransitionTo(newStatus)) {
            throw new InvalidOrderStateException(
                "Cannot change order status from " + previousStatus + " to " + newStatus
            );
        }


        order.setStatus(newStatus);


        OrderStatusHistory history = OrderStatusHistory.builder()
            .order(order)
            .previousStatus(previousStatus)
            .newStatus(newStatus)
            .reason(reason != null && !reason.isBlank() ? reason : "Status updated to " + newStatus)
            .build();

        orderStatusHistoryRepository.save(history);

        return order;
    }
}
