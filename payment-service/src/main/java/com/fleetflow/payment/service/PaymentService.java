package com.fleetflow.payment.service;

import com.fleetflow.payment.dto.request.CreatePaymentRequest;
import com.fleetflow.payment.dto.response.PaymentResponse;
import com.fleetflow.payment.entity.Payment;
import com.fleetflow.payment.enums.PaymentStatus;
import com.fleetflow.payment.exception.PaymentAlreadyExistsException;
import com.fleetflow.payment.exception.ResourceNotFoundException;
import com.fleetflow.payment.gateway.MockPaymentOutcome;
import com.fleetflow.payment.mapper.PaymentMapper;
import com.fleetflow.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaymentMapper paymentMapper;
    private final PaymentStatusService paymentStatusService;
    private final PaymentProcessor paymentProcessor;

    @Transactional
    public PaymentResponse createPayment(CreatePaymentRequest request) {
        Payment payment = paymentMapper.toEntity(request);
        Long orderId = payment.getOrderId();
        if (paymentRepository.existsByOrderId(orderId)) {
            throw new PaymentAlreadyExistsException(
                "Payment already exists for order: " + orderId
            );
        }
        return paymentMapper.toResponse(paymentRepository.saveAndFlush(payment));
    }

    @Transactional(readOnly = true)
    public PaymentResponse getPaymentById(UUID id) {
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payment with id " + id + " does not exist"));
        return paymentMapper.toResponse(payment);
    }

    @Transactional(readOnly = true)
    public PaymentResponse getPaymentByOrderId(Long orderId) {
        Payment payment = paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment with order id " + orderId + " does not exist"));
        return paymentMapper.toResponse(payment);
    }

    public PaymentResponse processPayment(UUID id, MockPaymentOutcome outcome) {
        PaymentResponse processing = paymentStatusService.changeStatus(id, PaymentStatus.PROCESSING, null);
        try {
            paymentProcessor.process(id, Objects.requireNonNullElse(outcome, MockPaymentOutcome.RANDOM));
        } catch (TaskRejectedException exception) {
            paymentStatusService.changeStatus(id, PaymentStatus.FAILED, "Payment processor is unavailable");
            throw exception;
        }
        return processing;
    }

    public PaymentResponse refundPayment(UUID id) {
        return paymentStatusService.changeStatus(id, PaymentStatus.REFUNDED, null);
    }
}
