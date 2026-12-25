package de.enes.webshop.transport.model;

import de.enes.webshop.order.model.ShippingAddress;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * The shipment of an order. There is at most one shipment per order.
 *
 * @param id              the id of the shipment
 * @param orderId         the shipped order
 * @param shippingAddress where it is shipped to
 * @param status          the status of the shipment
 * @param createdAt       when the shipment was created
 */
public record Shipment(UUID id, UUID orderId, ShippingAddress shippingAddress, ShipmentStatus status,
                       Instant createdAt) {

    public Shipment {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(orderId, "orderId");
        Objects.requireNonNull(shippingAddress, "shippingAddress");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(createdAt, "createdAt");
    }
}
