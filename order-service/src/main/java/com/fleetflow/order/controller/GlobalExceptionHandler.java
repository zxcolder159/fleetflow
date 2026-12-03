package com.fleetflow.order.controller;

import com.fleetflow.order.exception.InvalidOrderStateException;
import com.fleetflow.order.exception.ResourceNotFoundException;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.Comparator;
import java.util.Objects;

/**
 * Преобразует ошибки REST API заказов в ответы {@link ProblemDetail}.
 * Поле {@code code} позволяет клиенту различать ошибки с одинаковым HTTP-статусом.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    /**
     * Сообщает об отсутствии заказа или записи истории.
     *
     * @param exception ошибка поиска
     * @return описание ошибки с кодом {@code 404}
     */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail handleNotFound(ResourceNotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", exception.getMessage());
    }

    /**
     * Сообщает о переходе, запрещённом для текущего статуса заказа.
     *
     * @param exception ошибка изменения статуса
     * @return описание конфликта с кодом {@code 409}
     */
    @ExceptionHandler(InvalidOrderStateException.class)
    public ProblemDetail handleInvalidState(InvalidOrderStateException exception) {
        return problem(HttpStatus.CONFLICT, "INVALID_ORDER_STATE", exception.getMessage());
    }

    /**
     * Сообщает, что другая транзакция успела изменить версию заказа.
     *
     * @return описание конфликта с кодом {@code 409}
     */
    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ProblemDetail handleConcurrentUpdate() {
        return problem(HttpStatus.CONFLICT, "CONCURRENT_UPDATE", "The order was modified concurrently");
    }

    /**
     * Сообщает, какое поле сортировки не распознано.
     *
     * @param exception ошибка разрешения имени поля
     * @return описание ошибки с кодом {@code 400}
     */
    @ExceptionHandler(PropertyReferenceException.class)
    public ProblemDetail handleInvalidSort(PropertyReferenceException exception) {
        return problem(HttpStatus.BAD_REQUEST, "INVALID_SORT",
                "Unknown order sort field: " + exception.getPropertyName());
    }

    /**
     * Записывает непредвиденную ошибку в журнал и возвращает клиенту общий ответ.
     *
     * @param exception исходная ошибка запроса
     * @return описание ошибки с кодом {@code 500}
     */
    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception exception) {
        logger.error("Unexpected error while processing an order request", exception);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "An unexpected error occurred");
    }

    /** Добавляет сообщения валидации для полей запроса без переданных клиентом значений. */
    @Override
    protected @Nullable ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        var errors = exception.getBindingResult().getAllErrors().stream()
                .map(ValidationError::from)
                .sorted(Comparator.comparing(ValidationError::field, Comparator.nullsFirst(Comparator.naturalOrder()))
                        .thenComparing(ValidationError::message))
                .toList();
        ProblemDetail body = problem(status, "VALIDATION_FAILED", "Request validation failed");
        body.setProperty("errors", errors);
        return handleExceptionInternal(exception, body, headers, status, request);
    }

    /** Возвращает безопасное описание для отсутствующего или непригодного для чтения тела запроса. */
    @Override
    protected @Nullable ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException exception, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail body = problem(status, "MALFORMED_REQUEST", "Request body is missing or malformed");
        return handleExceptionInternal(exception, body, headers, status, request);
    }

    /** Указывает имя параметра, который не удалось преобразовать. */
    @Override
    protected @Nullable ResponseEntity<Object> handleTypeMismatch(
            TypeMismatchException exception, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail body = problem(status, "INVALID_PARAMETER", "Invalid request parameter");
        String parameter = exception.getPropertyName();
        if (parameter != null) {
            body.setProperty("parameter", parameter);
        }
        return handleExceptionInternal(exception, body, headers, status, request);
    }

    private static ProblemDetail problem(HttpStatusCode status, String code, String detail) {
        ProblemDetail body = ProblemDetail.forStatusAndDetail(status, detail);
        body.setProperty("code", code);
        return body;
    }

    private record ValidationError(@Nullable String field, String message) {
        private static ValidationError from(ObjectError error) {
            String field = error instanceof FieldError fieldError ? fieldError.getField() : null;
            return new ValidationError(field, Objects.requireNonNullElse(error.getDefaultMessage(), "Invalid value"));
        }
    }
}
