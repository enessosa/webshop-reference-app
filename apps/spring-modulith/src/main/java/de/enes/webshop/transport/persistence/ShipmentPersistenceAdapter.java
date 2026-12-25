package de.enes.webshop.transport.persistence;

import de.enes.webshop.transport.model.Shipment;
import de.enes.webshop.transport.port.ShipmentRepository;
import jakarta.persistence.EntityManager;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Persistence adapter for the {@link ShipmentRepository} port.
 */
@Component
class ShipmentPersistenceAdapter implements ShipmentRepository {

    private final ShipmentJpaRepository shipments;
    private final EntityManager entityManager;

    ShipmentPersistenceAdapter(final ShipmentJpaRepository shipments, final EntityManager entityManager) {
        this.shipments = shipments;
        this.entityManager = entityManager;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Shipment> findByOrderId(final UUID orderId) {
        return shipments.findByOrderId(orderId).map(ShipmentEntity::toDomain);
    }

    @Override
    @Transactional
    public void save(final Shipment shipment) {
        entityManager.persist(new ShipmentEntity(shipment));
    }
}
