package de.enes.webshop.transport.config;

import de.enes.webshop.transport.port.ShipmentRepository;
import de.enes.webshop.transport.service.ShipmentService;
import java.time.Clock;
import java.util.UUID;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Wires the framework-free shipment service with the Spring adapters behind its ports.
 */
@Configuration
class TransportConfiguration {

    @Bean
    ShipmentService shipmentService(final ShipmentRepository shipments) {
        return new ShipmentService(shipments, Clock.systemUTC(), UUID::randomUUID);
    }
}
