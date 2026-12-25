package de.enes.webshop.transport.persistence;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data repository for shipments. Only used by {@link ShipmentPersistenceAdapter}.
 */
interface ShipmentJpaRepository extends JpaRepository<ShipmentEntity, UUID> {

    Optional<ShipmentEntity> findByOrderId(UUID orderId);
}
