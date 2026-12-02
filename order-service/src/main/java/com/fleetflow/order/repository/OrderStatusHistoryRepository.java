package com.fleetflow.order.repository;

import com.fleetflow.order.entity.OrderStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Доступ к хронологии заказов с устойчивым порядком при совпадении времени записей. */
@Repository
public interface OrderStatusHistoryRepository extends JpaRepository<OrderStatusHistory, UUID> {

    /**
     * Выбирает историю заказа по возрастанию времени и идентификатора записи.
     *
     * @param orderId идентификатор заказа
     * @return история от первой записи к последней
     */
    List<OrderStatusHistory> findAllByOrder_IdOrderByCreatedAtAscIdAsc(Long orderId);

    /**
     * Выбирает последнюю запись по времени и идентификатору в обратном порядке.
     *
     * @param orderId идентификатор заказа
     * @return последняя запись, если история существует
     */
    Optional<OrderStatusHistory> findFirstByOrder_IdOrderByCreatedAtDescIdDesc(Long orderId);
}
