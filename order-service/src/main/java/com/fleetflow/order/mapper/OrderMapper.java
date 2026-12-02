package com.fleetflow.order.mapper;

import com.fleetflow.order.dto.request.CreateOrderRequest;
import com.fleetflow.order.dto.response.OrderResponse;
import com.fleetflow.order.entity.Order;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

/**
 * Преобразует данные между моделью хранения заказа и объектами REST API.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface OrderMapper {

    /**
     * Переносит данные создания в новую сущность. Служебные поля заполняются при создании и сохранении заказа.
     *
     * @param request входные данные нового заказа
     * @return сущность для сохранения
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "version", ignore = true)
    Order toEntity(CreateOrderRequest request);

    /**
     * Формирует ответ из текущего состояния сущности.
     *
     * @param order заказ
     * @return представление заказа для API
     */
    OrderResponse toResponse(Order order);
}
