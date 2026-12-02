package com.fleetflow.order.service;

import com.fleetflow.order.entity.Order;
import com.fleetflow.order.enums.OrderStatus;
import com.fleetflow.order.exception.InvalidOrderStateException;
import com.fleetflow.order.exception.ResourseNotFoundException;
import com.fleetflow.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@RequiredArgsConstructor
@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderStatusHistoryService orderStatusHistoryService;

    @Transactional
    public Order createOrder(Order order) {
        order.setStatus(OrderStatus.CREATED);

        Order savedOrder = orderRepository.save(order);

        orderStatusHistoryService.saveHistory(savedOrder, null, OrderStatus.CREATED, "Order created");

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
        return orderRepository.findAll(pageable);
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
        orderStatusHistoryService.saveHistory(order, previousStatus, newStatus, reason);
        return order;
    }
}
