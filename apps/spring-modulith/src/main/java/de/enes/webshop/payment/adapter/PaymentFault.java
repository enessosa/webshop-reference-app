package de.enes.webshop.payment.adapter;

/**
 * Injected fault of the payment domain ({@code FAULT_PAYMENT}), used by Study 03.
 */
enum PaymentFault {
    /** Normal operation. */
    OFF,
    /** Every payment terminates the process. */
    CRASH
}
