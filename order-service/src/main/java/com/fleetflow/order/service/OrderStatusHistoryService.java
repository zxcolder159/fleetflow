package com.fleetflow.order.service;

import com.fleetflow.order.dto.response.OrderStatusHistoryResponse;
import com.fleetflow.order.entity.Order;
import com.fleetflow.order.entity.OrderStatusHistory;
import com.fleetflow.order.enums.OrderStatus;
import com.fleetflow.order.exception.ResourceNotFoundException;
import com.fleetflow.order.mapper.OrderStatusHistoryMapper;
import com.fleetflow.order.repository.OrderRepository;
import com.fleetflow.order.repository.OrderStatusHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Записывает изменения статуса и предоставляет хронологию конкретного заказа.
 */
@Service
@RequiredArgsConstructor
public class OrderStatusHistoryService {

    private final OrderRepository orderRepository;
    private final OrderStatusHistoryRepository orderStatusHistoryRepository;
    private final OrderStatusHistoryMapper orderStatusHistoryMapper;

    /**
     * Добавляет запись в рамках транзакции изменения заказа.
     *
     * @param order заказ, к которому относится запись
     * @param previousStatus предыдущий статус или {@code null} при создании заказа
     * @param newStatus статус после изменения
     * @param reason причина изменения. Для пустого значения используется причина по умолчанию
     */
    @Transactional
    void saveHistory(Order order, OrderStatus previousStatus, OrderStatus newStatus, String reason) {
        String historyReason = reason != null && !reason.isBlank() ? reason : "Status updated to " + newStatus;
        orderStatusHistoryRepository.save(orderStatusHistoryMapper.toEntity(order, previousStatus, newStatus, historyReason));
    }

    /**
     * Возвращает историю от первой записи к последней.
     *
     * @param orderId идентификатор заказа
     * @return история заказа. Список пуст, если заказ существует и записей для него ещё нет
     * @throws ResourceNotFoundException если заказ отсутствует
     */
    @Transactional(readOnly = true)
    public List<OrderStatusHistoryResponse> getHistoryByOrderId(Long orderId) {
        List<OrderStatusHistory> history = orderStatusHistoryRepository.findAllByOrder_IdOrderByCreatedAtAscIdAsc(orderId);
        if (history.isEmpty() && !orderRepository.existsById(orderId)) {
            throw new ResourceNotFoundException("Order with id " + orderId + " does not exist");
        }
        return orderStatusHistoryMapper.toResponses(history);
    }

    /**
     * Возвращает последнюю запись истории по времени создания.
     *
     * @param orderId идентификатор заказа
     * @return последняя запись истории
     * @throws ResourceNotFoundException если записи истории для заказа отсутствуют
     */
    @Transactional(readOnly = true)
    public OrderStatusHistoryResponse getLatestHistoryByOrderId(Long orderId) {
        return orderStatusHistoryRepository.findFirstByOrder_IdOrderByCreatedAtDescIdDesc(orderId)
                .map(orderStatusHistoryMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("No status history for order with id " + orderId));
    }
}
