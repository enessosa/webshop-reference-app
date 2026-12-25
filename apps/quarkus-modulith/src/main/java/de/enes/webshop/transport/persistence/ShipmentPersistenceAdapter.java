package de.enes.webshop.transport.persistence;

import de.enes.webshop.transport.model.Shipment;
import de.enes.webshop.transport.port.ShipmentRepository;
import jakarta.inject.Singleton;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistence adapter for the {@link ShipmentRepository} port.
 */
@Singleton
class ShipmentPersistenceAdapter implements ShipmentRepository {

    private final EntityManager entityManager;

    ShipmentPersistenceAdapter(final EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    @Transactional
    public Optional<Shipment> findByOrderId(final UUID orderId) {
        return entityManager.createQuery("select s from ShipmentEntity s where s.orderId = :orderId",
                        ShipmentEntity.class)
                .setParameter("orderId", orderId)
                .getResultStream()
                .findFirst()
                .map(ShipmentEntity::toDomain);
    }

    @Override
    @Transactional
    public void save(final Shipment shipment) {
        entityManager.persist(new ShipmentEntity(shipment));
    }
}
