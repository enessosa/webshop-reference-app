package de.enes.webshop.transport.config;

import de.enes.webshop.transport.port.ShipmentRepository;
import de.enes.webshop.transport.service.ShipmentService;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;
import java.time.Clock;
import java.util.UUID;

/**
 * Wires the framework-free shipment service with the Quarkus adapters behind its ports.
 */
@Singleton
class TransportConfiguration {

    @Produces
    @Singleton
    ShipmentService shipmentService(final ShipmentRepository shipments) {
        return new ShipmentService(shipments, Clock.systemUTC(), UUID::randomUUID);
    }
}
