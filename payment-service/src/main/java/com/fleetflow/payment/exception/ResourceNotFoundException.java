package com.fleetflow.payment.exception;

/** Запрошенный платёж отсутствует. */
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
