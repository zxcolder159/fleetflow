package com.fleetflow.payment.controller;

import com.fleetflow.payment.exception.InvalidPaymentStateException;
import com.fleetflow.payment.exception.PaymentAlreadyExistsException;
import com.fleetflow.payment.exception.ResourceNotFoundException;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class PaymentExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail handleNotFound(ResourceNotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", exception.getMessage());
    }

    @ExceptionHandler(InvalidPaymentStateException.class)
    public ProblemDetail handleInvalidState(InvalidPaymentStateException exception) {
        return problem(HttpStatus.CONFLICT, "INVALID_PAYMENT_STATE", exception.getMessage());
    }

    @ExceptionHandler(PaymentAlreadyExistsException.class)
    public ProblemDetail handleDuplicatePayment(PaymentAlreadyExistsException exception) {
        return problem(HttpStatus.CONFLICT, "PAYMENT_ALREADY_EXISTS", exception.getMessage());
    }

    @ExceptionHandler(TaskRejectedException.class)
    public ProblemDetail handleProcessorUnavailable() {
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "PAYMENT_PROCESSOR_UNAVAILABLE", "Payment processor is unavailable");
    }

    private static ProblemDetail problem(HttpStatus status, String code, String detail) {
        ProblemDetail body = ProblemDetail.forStatusAndDetail(status, detail);
        body.setProperty("code", code);
        return body;
    }
}
