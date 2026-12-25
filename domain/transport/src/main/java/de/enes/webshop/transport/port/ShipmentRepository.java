package de.enes.webshop.transport.port;

import de.enes.webshop.transport.model.Shipment;
import java.util.Optional;
import java.util.UUID;

/**
 * Port for storing shipments. Implemented by the persistence adapter of each variant.
 */
public interface ShipmentRepository {

    /**
     * Finds the shipment of an order.
     *
     * @param orderId the order
     * @return the shipment, or empty if there is none yet
     */
    Optional<Shipment> findByOrderId(UUID orderId);

    /**
     * Stores a new shipment.
     *
     * @param shipment the shipment to store
     */
    void save(Shipment shipment);
}
