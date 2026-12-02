package com.fleetflow.order.repository;

import com.fleetflow.order.entity.OrderStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface OrderStatusHistoryRepository
    extends JpaRepository<OrderStatusHistory, Long> {

}
