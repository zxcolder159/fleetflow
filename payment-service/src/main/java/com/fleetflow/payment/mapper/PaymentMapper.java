package com.fleetflow.payment.mapper;

import com.fleetflow.payment.dto.request.CreatePaymentRequest;
import com.fleetflow.payment.dto.response.PaymentResponse;
import com.fleetflow.payment.entity.Payment;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

/** Преобразует данные между DTO и сущностью платежа. */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface PaymentMapper {

    /** Создаёт сущность с начальным статусом {@code PENDING}. */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "paymentStatus", ignore = true)
    @Mapping(target = "failureReason", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "version", ignore = true)
    Payment toEntity(CreatePaymentRequest request);

    /** Возвращает текущее состояние платежа. */
    PaymentResponse toResponse(Payment payment);
}
