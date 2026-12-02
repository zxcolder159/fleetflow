package com.fleetflow.order.repository;

import com.fleetflow.order.entity.OrderStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface OrderStatusHistoryRepository extends JpaRepository<OrderStatusHistory, UUID> {

    List<OrderStatusHistory> findAllByOrder_IdOrderByCreatedAtAscIdAsc(Long orderId);

    Optional<OrderStatusHistory> findFirstByOrder_IdOrderByCreatedAtDescIdDesc(Long orderId);
}
