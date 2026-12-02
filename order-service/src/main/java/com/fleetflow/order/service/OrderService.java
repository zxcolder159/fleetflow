package com.fleetflow.order.service;

import com.fleetflow.order.dto.request.CreateOrderRequest;
import com.fleetflow.order.dto.request.UpdateOrderStatusRequest;
import com.fleetflow.order.dto.response.OrderResponse;
import com.fleetflow.order.entity.Order;
import com.fleetflow.order.enums.OrderStatus;
import com.fleetflow.order.exception.InvalidOrderStateException;
import com.fleetflow.order.exception.ResourseNotFoundException;
import com.fleetflow.order.mapper.OrderMapper;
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
    private final OrderMapper orderMapper;

    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request) {
        Order order = orderMapper.toEntity(request);
        order.setStatus(OrderStatus.CREATED);

        Order savedOrder = orderRepository.save(order);
        orderStatusHistoryService.saveHistory(savedOrder, null, OrderStatus.CREATED, "Order created");
        orderRepository.flush();
        return orderMapper.toResponse(savedOrder);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long id) {
        return orderMapper.toResponse(findOrder(id));
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> getAllOrders(Pageable pageable) {
        return orderRepository.findAll(pageable).map(orderMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> getOrdersByCustomerId(UUID customerId, Pageable pageable) {
        return orderRepository.getOrdersByCustomerId(customerId, pageable).map(orderMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> getOrdersByStatus(OrderStatus status, Pageable pageable) {
        return orderRepository.getOrdersByStatus(status, pageable).map(orderMapper::toResponse);
    }

    @Transactional
    public OrderResponse updateOrderStatus(Long id, UpdateOrderStatusRequest request) {
        Order order = findOrder(id);
        OrderStatus previousStatus = order.getStatus();
        OrderStatus newStatus = request.newStatus();

        if (previousStatus == newStatus) {
            return orderMapper.toResponse(order);
        }

        if (newStatus == null || !previousStatus.canTransitionTo(newStatus)) {
            throw new InvalidOrderStateException(
                "Cannot change order status from " + previousStatus + " to " + newStatus
            );
        }

        order.setStatus(newStatus);
        orderStatusHistoryService.saveHistory(order, previousStatus, newStatus, request.reason());
        orderRepository.flush();
        return orderMapper.toResponse(order);
    }

    private Order findOrder(Long id) {
        return orderRepository.getOrderById(id)
                .orElseThrow(() -> new ResourseNotFoundException("Order with id " + id + " does not exist"));
    }
}
