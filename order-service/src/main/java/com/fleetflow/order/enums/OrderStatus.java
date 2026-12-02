package com.fleetflow.order.enums;

import java.util.Set;

/**
 * Этапы жизненного цикла заказа и правила перехода между ними.
 */
public enum OrderStatus {
    /** Заказ создан и ожидает оплаты. */
    CREATED,
    /** Оплата подтверждена. */
    PAID,
    /** Для доставки назначен курьер. */
    COURIER_ASSIGNED,
    /** Курьер забрал отправление. */
    PICKED_UP,
    /** Отправление доставлено получателю. Конечный статус. */
    DELIVERED,
    /** Заказ отменён. Конечный статус. */
    CANCELLED,
    /** Платёж не прошёл. Оплату можно повторить. */
    PAYMENT_FAILED;

    /**
     * Проверяет, разрешена ли отмена на текущем этапе доставки.
     *
     * @return {@code true}, если заказ можно перевести в статус {@link #CANCELLED}
     */
    public boolean isCancellable() {
        return switch (this) {
            case CREATED, PAID, COURIER_ASSIGNED, PAYMENT_FAILED -> true;
            case PICKED_UP, DELIVERED, CANCELLED -> false;
        };
    }

    /**
     * Проверяет переход из текущего статуса в другой. Повторную установку текущего
     * статуса сервис обрабатывает как идемпотентную операцию.
     *
     * @param nextStatus целевой статус, отличный от {@code null}
     * @return {@code true}, если переход входит в жизненный цикл заказа
     */
    public boolean canTransitionTo(OrderStatus nextStatus) {
        return switch (this) {
            case CREATED -> Set.of(PAID, PAYMENT_FAILED, CANCELLED).contains(nextStatus);
            case PAYMENT_FAILED -> Set.of(PAID, CANCELLED).contains(nextStatus);
            case PAID -> Set.of(COURIER_ASSIGNED, CANCELLED).contains(nextStatus);
            case COURIER_ASSIGNED -> Set.of(PICKED_UP, CANCELLED).contains(nextStatus);
            case PICKED_UP -> Set.of(DELIVERED).contains(nextStatus);
            case DELIVERED, CANCELLED -> false;
        };
    }
}
