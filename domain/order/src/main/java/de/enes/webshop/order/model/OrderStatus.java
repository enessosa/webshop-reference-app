package de.enes.webshop.order.model;

/**
 * Status of an order: {@code PENDING → CONFIRMED} or {@code PENDING → CANCELLED}.
 */
public enum OrderStatus {
    /** The order is created; stock and payment are not settled yet. */
    PENDING,
    /** Stock is reserved and the payment is authorised. */
    CONFIRMED,
    /** The order failed, see {@link CancellationReason}. */
    CANCELLED
}
