package com.fleetflow.payment.controller;

import com.fleetflow.payment.dto.request.CreatePaymentRequest;
import com.fleetflow.payment.dto.request.ProcessPaymentRequest;
import com.fleetflow.payment.dto.response.PaymentResponse;
import com.fleetflow.payment.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping(PaymentController.PAYMENTS_PATH)
@RequiredArgsConstructor
public class PaymentController {

    static final String PAYMENTS_PATH = "/api/v1/payments";

    private final PaymentService paymentService;

    @PostMapping
    public ResponseEntity<PaymentResponse> createPayment(@Valid @RequestBody CreatePaymentRequest request) {
        PaymentResponse payment = paymentService.createPayment(request);
        return ResponseEntity.created(paymentLocation(payment.id())).body(payment);
    }

    @GetMapping("/{id}")
    public PaymentResponse getPayment(@PathVariable UUID id) {
        return paymentService.getPaymentById(id);
    }

    @GetMapping("/order/{orderId}")
    public PaymentResponse getPaymentByOrder(@PathVariable Long orderId) {
        return paymentService.getPaymentByOrderId(orderId);
    }

    @PostMapping("/{id}/process")
    public ResponseEntity<PaymentResponse> processPayment(
            @PathVariable UUID id, @RequestBody(required = false) ProcessPaymentRequest request) {
        PaymentResponse payment = paymentService.processPayment(id, request == null ? null : request.outcome());
        return ResponseEntity.accepted().location(paymentLocation(id)).body(payment);
    }

    @PostMapping("/{id}/refund")
    public PaymentResponse refundPayment(@PathVariable UUID id) {
        return paymentService.refundPayment(id);
    }

    private static URI paymentLocation(UUID id) {
        return ServletUriComponentsBuilder.fromCurrentContextPath()
                .path(PAYMENTS_PATH + "/{id}")
                .buildAndExpand(id)
                .toUri();
    }
}
