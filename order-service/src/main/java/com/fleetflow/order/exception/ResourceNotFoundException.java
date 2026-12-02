package com.fleetflow.order.exception;

/** Запрошенный заказ или запись истории отсутствуют. */
public class ResourceNotFoundException extends RuntimeException {
    /**
     * Создаёт ошибку поиска ресурса.
     *
     * @param message описание запрошенного ресурса
     */
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
