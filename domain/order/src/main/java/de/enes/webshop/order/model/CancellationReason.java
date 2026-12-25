package de.enes.webshop.order.model;

/**
 * Why an order was cancelled.
 */
public enum CancellationReason {
    /** At least one product had not enough stock; nothing was reserved. */
    OUT_OF_STOCK,
    /** The payment was declined; the reservation was released. */
    PAYMENT_DECLINED
}
