package de.enes.webshop.product.model;

/**
 * Status of a stock reservation.
 */
public enum ReservationStatus {
    /** The stock is taken out for the order. */
    RESERVED,
    /** The stock was given back (compensation, e.g. after a declined payment). */
    RELEASED
}
