package com.fleetflow.payment.service;

import com.fleetflow.payment.dto.response.PaymentResponse;
import com.fleetflow.payment.entity.Payment;
import com.fleetflow.payment.enums.PaymentStatus;
import com.fleetflow.payment.exception.InvalidPaymentStateException;
import com.fleetflow.payment.exception.ResourceNotFoundException;
import com.fleetflow.payment.mapper.PaymentMapper;
import com.fleetflow.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentStatusService {

    private final PaymentRepository paymentRepository;
    private final PaymentMapper paymentMapper;

    /** Проверяет и фиксирует переход под блокировкой строки в короткой транзакции. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public PaymentResponse changeStatus(UUID id, PaymentStatus nextStatus, String failureReason) {
        Payment payment = paymentRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payment with id " + id + " does not exist"));
        PaymentStatus currentStatus = payment.getPaymentStatus();
        if (!currentStatus.canTransitionTo(nextStatus)) {
            throw new InvalidPaymentStateException(id, currentStatus, nextStatus);
        }

        payment.setPaymentStatus(nextStatus);
        payment.setFailureReason(nextStatus == PaymentStatus.FAILED ? failureReason : null);
        paymentRepository.flush();
        return paymentMapper.toResponse(payment);
    }
}
