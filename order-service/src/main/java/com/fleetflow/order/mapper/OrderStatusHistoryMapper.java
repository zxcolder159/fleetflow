package com.fleetflow.order.mapper;

import com.fleetflow.order.dto.response.OrderStatusHistoryResponse;
import com.fleetflow.order.entity.Order;
import com.fleetflow.order.entity.OrderStatusHistory;
import com.fleetflow.order.enums.OrderStatus;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

import java.util.List;

/**
 * Преобразует записи истории между моделью хранения и объектами REST API.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface OrderStatusHistoryMapper {

    /**
     * Создаёт запись истории. Идентификатор и время создания назначаются при сохранении.
     *
     * @param order заказ, к которому относится изменение
     * @param previousStatus прежний статус или {@code null} при создании заказа
     * @param newStatus установленный статус
     * @param reason подготовленная причина изменения
     * @return запись для сохранения
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "order", source = "order")
    @Mapping(target = "createdAt", ignore = true)
    OrderStatusHistory toEntity(Order order, OrderStatus previousStatus, OrderStatus newStatus, String reason);

    /**
     * Преобразует запись истории, представляя связанный заказ его идентификатором.
     *
     * @param history запись истории
     * @return представление записи для API
     */
    @Mapping(target = "orderId", source = "order.id")
    OrderStatusHistoryResponse toResponse(OrderStatusHistory history);

    /**
     * Преобразует список записей с сохранением исходного порядка.
     *
     * @param history записи истории
     * @return представления записей для API
     */
    List<OrderStatusHistoryResponse> toResponses(List<OrderStatusHistory> history);
}
