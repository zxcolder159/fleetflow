package com.fleetflow.order.repository;

import com.fleetflow.order.entity.Order;
import com.fleetflow.order.enums.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

/** Доступ к заказам и выборки по атрибутам, используемым в REST API. */
@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
    /**
     * Ищет заказ по его идентификатору.
     *
     * @param id идентификатор заказа
     * @return заказ, если он существует
     */
    Optional<Order> getOrderById(Long id);

    /**
     * Выбирает заказы одного клиента.
     *
     * @param customerId идентификатор клиента
     * @param pageable параметры страницы и сортировки
     * @return страница заказов клиента
     */
    Page<Order> getOrdersByCustomerId(UUID customerId, Pageable pageable);

    /**
     * Выбирает заказы в указанном текущем статусе.
     *
     * @param status статус заказа
     * @param pageable параметры страницы и сортировки
     * @return страница заказов, подходящих под фильтр
     */
    Page<Order> getOrdersByStatus(OrderStatus status, Pageable pageable);
}
