package de.enes.webshop.order.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Event: an order was confirmed and can be shipped. Consumed by the transport domain.
 *
 * @param orderId         the confirmed order
 * @param customerId      the customer who placed it
 * @param shippingAddress where it is shipped to
 * @param confirmedAt     when it was confirmed
 */
public record OrderConfirmed(UUID orderId, String customerId, ShippingAddress shippingAddress, Instant confirmedAt) {
}
