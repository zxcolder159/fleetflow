package com.fleetflow.order.controller;

import com.fleetflow.order.exception.InvalidOrderStateException;
import com.fleetflow.order.exception.ResourceNotFoundException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Преобразует ошибки операций с заказами в HTTP-ответы формата {@link ProblemDetail}.
 */
@RestControllerAdvice
public class OrderExceptionHandler extends ResponseEntityExceptionHandler {

    /**
     * Сообщает об отсутствии заказа или записи истории.
     *
     * @param exception ошибка поиска
     * @return описание ошибки с кодом {@code 404}
     */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail handleNotFound(ResourceNotFoundException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    /**
     * Сообщает о переходе, запрещённом для текущего статуса заказа.
     *
     * @param exception ошибка изменения статуса
     * @return описание конфликта с кодом {@code 409}
     */
    @ExceptionHandler(InvalidOrderStateException.class)
    public ProblemDetail handleInvalidState(InvalidOrderStateException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
    }

    /**
     * Сообщает, что другая транзакция успела изменить версию заказа.
     *
     * @return описание конфликта с кодом {@code 409}
     */
    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ProblemDetail handleConcurrentUpdate() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "The order was modified concurrently");
    }

    /**
     * Сообщает, какое поле сортировки не распознано.
     *
     * @param exception ошибка разрешения имени поля
     * @return описание ошибки с кодом {@code 400}
     */
    @ExceptionHandler(PropertyReferenceException.class)
    public ProblemDetail handleInvalidSort(PropertyReferenceException exception) {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST, "Unknown order sort field: " + exception.getPropertyName());
    }
}
