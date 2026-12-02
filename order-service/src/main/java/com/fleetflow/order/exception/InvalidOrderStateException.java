package com.fleetflow.order.exception;

/** Запрошенный переход запрещён текущим состоянием заказа. */
public class InvalidOrderStateException extends RuntimeException {
    /**
     * Создаёт ошибку изменения статуса.
     *
     * @param message описание причины отказа
     */
    public InvalidOrderStateException(String message) {
        super(message);
    }
}
