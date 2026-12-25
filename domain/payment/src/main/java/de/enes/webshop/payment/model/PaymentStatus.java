package de.enes.webshop.payment.model;

/**
 * Result of a payment.
 */
public enum PaymentStatus {
    /** The amount was authorised. */
    AUTHORIZED,
    /** The payment was declined. */
    DECLINED
}
