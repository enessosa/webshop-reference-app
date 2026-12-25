package de.enes.webshop.transport.service;

import de.enes.webshop.order.model.OrderConfirmed;
import de.enes.webshop.transport.model.Shipment;
import de.enes.webshop.transport.model.ShipmentStatus;
import de.enes.webshop.transport.port.ShipmentRepository;
import java.time.Clock;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Business logic of the transport domain. Identical in all variants; only the adapters behind the ports change.
 */
public class ShipmentService {

    private final ShipmentRepository shipments;
    private final Clock clock;
    private final Supplier<UUID> ids;

    public ShipmentService(final ShipmentRepository shipments, final Clock clock, final Supplier<UUID> ids) {
        this.shipments = shipments;
        this.clock = clock;
        this.ids = ids;
    }

    /**
     * Creates the shipment for a confirmed order.
     *
     * <p>Idempotent per order: if the event arrives twice, the existing shipment is returned
     * and no second one is created.
     *
     * @param event the confirmed order
     * @return the shipment
     */
    public Shipment onOrderConfirmed(final OrderConfirmed event) {
        Optional<Shipment> existing = shipments.findByOrderId(event.orderId());
        if (existing.isPresent()) {
            return existing.get();
        }
        Shipment shipment = new Shipment(ids.get(), event.orderId(), event.shippingAddress(),
                ShipmentStatus.CREATED, clock.instant());
        shipments.save(shipment);
        return shipment;
    }

    /**
     * Finds the shipment of an order.
     *
     * @param orderId the order
     * @return the shipment, or empty if there is none yet
     */
    public Optional<Shipment> findShipment(final UUID orderId) {
        return shipments.findByOrderId(orderId);
    }
}
