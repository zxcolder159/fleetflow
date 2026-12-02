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

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface OrderStatusHistoryMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "order", source = "order")
    @Mapping(target = "createdAt", ignore = true)
    OrderStatusHistory toEntity(Order order, OrderStatus previousStatus, OrderStatus newStatus, String reason);

    @Mapping(target = "orderId", source = "order.id")
    OrderStatusHistoryResponse toResponse(OrderStatusHistory history);

    List<OrderStatusHistoryResponse> toResponses(List<OrderStatusHistory> history);
}
