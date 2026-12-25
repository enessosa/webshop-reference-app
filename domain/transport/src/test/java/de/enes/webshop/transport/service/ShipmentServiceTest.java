package de.enes.webshop.transport.service;

import static org.assertj.core.api.Assertions.assertThat;

import de.enes.webshop.order.model.OrderConfirmed;
import de.enes.webshop.order.model.ShippingAddress;
import de.enes.webshop.transport.model.Shipment;
import de.enes.webshop.transport.model.ShipmentStatus;
import de.enes.webshop.transport.port.ShipmentRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ShipmentServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-06T10:00:01Z");
    private static final UUID ORDER = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final ShippingAddress ADDRESS =
            new ShippingAddress("Erika Mustermann", "Lothstraße 64", "80335", "München", "DE");
    private static final OrderConfirmed EVENT =
            new OrderConfirmed(ORDER, "c1", ADDRESS, Instant.parse("2026-12-06T10:00:00Z"));

    private final InMemoryShipments shipments = new InMemoryShipments();
    private final ShipmentService service = new ShipmentService(shipments, Clock.fixed(NOW, ZoneOffset.UTC),
            () -> UUID.fromString("00000000-0000-0000-0000-0000000000aa"));

    @Test
    void createsShipmentForConfirmedOrder() {
        Shipment shipment = service.onOrderConfirmed(EVENT);

        assertThat(shipment.orderId()).isEqualTo(ORDER);
        assertThat(shipment.shippingAddress()).isEqualTo(ADDRESS);
        assertThat(shipment.status()).isEqualTo(ShipmentStatus.CREATED);
        assertThat(shipment.createdAt()).isEqualTo(NOW);
        assertThat(service.findShipment(ORDER)).contains(shipment);
    }

    @Test
    void duplicateEventCreatesOnlyOneShipment() {
        Shipment first = service.onOrderConfirmed(EVENT);
        Shipment second = service.onOrderConfirmed(EVENT);

        assertThat(second).isEqualTo(first);
        assertThat(shipments.saved).isEqualTo(1);
    }

    private static final class InMemoryShipments implements ShipmentRepository {
        private final Map<UUID, Shipment> byOrder = new HashMap<>();
        private int saved;

        @Override
        public Optional<Shipment> findByOrderId(final UUID orderId) {
            return Optional.ofNullable(byOrder.get(orderId));
        }

        @Override
        public void save(final Shipment shipment) {
            saved++;
            byOrder.put(shipment.orderId(), shipment);
        }
    }
}
