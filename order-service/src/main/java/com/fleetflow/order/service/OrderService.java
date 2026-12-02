package com.fleetflow.order.service;

import com.fleetflow.order.dto.request.CreateOrderRequest;
import com.fleetflow.order.dto.request.UpdateOrderStatusRequest;
import com.fleetflow.order.dto.response.OrderResponse;
import com.fleetflow.order.entity.Order;
import com.fleetflow.order.enums.OrderStatus;
import com.fleetflow.order.exception.InvalidOrderStateException;
import com.fleetflow.order.exception.ResourceNotFoundException;
import com.fleetflow.order.mapper.OrderMapper;
import com.fleetflow.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Создаёт заказы, выполняет поиск и применяет допустимые изменения статуса.
 * Изменение заказа и соответствующая запись истории сохраняются в одной транзакции.
 */
@RequiredArgsConstructor
@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderStatusHistoryService orderStatusHistoryService;
    private final OrderMapper orderMapper;

    /**
     * Создаёт заказ в статусе {@link OrderStatus#CREATED} и добавляет первую запись истории.
     *
     * @param request данные нового заказа
     * @return созданный заказ с назначенными идентификатором, временем создания и версией
     */
    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request) {
        Order order = orderMapper.toEntity(request);
        order.setStatus(OrderStatus.CREATED);

        Order savedOrder = orderRepository.save(order);
        orderStatusHistoryService.saveHistory(savedOrder, null, OrderStatus.CREATED, "Order created");
        orderRepository.flush();
        return orderMapper.toResponse(savedOrder);
    }

    /**
     * Возвращает текущее состояние заказа по его идентификатору.
     *
     * @param id идентификатор заказа
     * @return данные заказа
     * @throws ResourceNotFoundException если заказ отсутствует
     */
    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long id) {
        return orderMapper.toResponse(findOrder(id));
    }

    /**
     * Возвращает страницу заказов со стабильным порядком по идентификатору
     * при совпадении значений в заданной сортировке.
     *
     * @param pageable параметры страницы и сортировки
     * @return страница заказов с общим количеством записей
     */
    @Transactional(readOnly = true)
    public Page<OrderResponse> getAllOrders(Pageable pageable) {
        return orderRepository.findAll(withStableOrder(pageable)).map(orderMapper::toResponse);
    }

    /**
     * Возвращает заказы указанного клиента.
     *
     * @param customerId идентификатор клиента
     * @param pageable параметры страницы и сортировки
     * @return страница заказов клиента
     */
    @Transactional(readOnly = true)
    public Page<OrderResponse> getOrdersByCustomerId(UUID customerId, Pageable pageable) {
        return orderRepository.getOrdersByCustomerId(customerId, withStableOrder(pageable))
                .map(orderMapper::toResponse);
    }

    /**
     * Возвращает заказы в указанном текущем статусе.
     *
     * @param status статус, по которому отбираются заказы
     * @param pageable параметры страницы и сортировки
     * @return страница заказов, подходящих под фильтр
     */
    @Transactional(readOnly = true)
    public Page<OrderResponse> getOrdersByStatus(OrderStatus status, Pageable pageable) {
        return orderRepository.getOrdersByStatus(status, withStableOrder(pageable)).map(orderMapper::toResponse);
    }

    /**
     * Применяет допустимый переход. Повторная установка текущего статуса сохраняет
     * прежнюю версию заказа и историю.
     *
     * @param id идентификатор заказа
     * @param request целевой статус и необязательная причина изменения
     * @return текущее состояние заказа после обработки запроса
     * @throws ResourceNotFoundException если заказ отсутствует
     * @throws InvalidOrderStateException если целевой статус отсутствует или переход запрещён
     */
    @Transactional
    public OrderResponse updateOrderStatus(Long id, UpdateOrderStatusRequest request) {
        return applyStatus(id, request.newStatus(), request.reason());
    }

    /**
     * Переводит заказ в статус {@link OrderStatus#CANCELLED}, если это допускает
     * его текущий статус. Повторная отмена возвращает уже отменённый заказ.
     *
     * @param id идентификатор заказа
     * @param reason причина отмены или {@code null} для записи причины по умолчанию
     * @return отменённый заказ
     * @throws ResourceNotFoundException если заказ отсутствует
     * @throws InvalidOrderStateException если заказ достиг этапа, на котором отмена запрещена
     */
    @Transactional
    public OrderResponse cancelOrder(Long id, String reason) {
        return applyStatus(id, OrderStatus.CANCELLED, reason);
    }

    private OrderResponse applyStatus(Long id, OrderStatus newStatus, String reason) {
        Order order = findOrder(id);
        OrderStatus previousStatus = order.getStatus();

        if (previousStatus == newStatus) {
            return orderMapper.toResponse(order);
        }

        if (newStatus == null || !previousStatus.canTransitionTo(newStatus)) {
            throw new InvalidOrderStateException(
                "Cannot change order status from " + previousStatus + " to " + newStatus
            );
        }

        order.setStatus(newStatus);
        orderStatusHistoryService.saveHistory(order, previousStatus, newStatus, reason);
        // Синхронизация с БД обновляет версию и время изменения до формирования ответа.
        orderRepository.flush();
        return orderMapper.toResponse(order);
    }

    /** Добавляет идентификатор к сортировке для устойчивого порядка между страницами. */
    private Pageable withStableOrder(Pageable pageable) {
        if (pageable.getSort().getOrderFor("id") != null) {
            return pageable;
        }
        Sort sort = pageable.getSort().and(Sort.by("id"));
        return pageable.isPaged()
                ? PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort)
                : Pageable.unpaged(sort);
    }

    private Order findOrder(Long id) {
        return orderRepository.getOrderById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order with id " + id + " does not exist"));
    }
}
