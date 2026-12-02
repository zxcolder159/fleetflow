package com.fleetflow.order.repository;

import com.fleetflow.order.entity.Order;
import com.fleetflow.order.enums.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
    Optional<Order> getOrderById(Long id);

    Page<Order> getAll(Pageable pageable);

    Page<Order> getOrdersByCustomerId(UUID customerId, Pageable pageable);

    Page<Order> getOrdersByStatus(OrderStatus status, Pageable pageable);
}
