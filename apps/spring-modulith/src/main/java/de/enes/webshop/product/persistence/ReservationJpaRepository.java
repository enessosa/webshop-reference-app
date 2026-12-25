package de.enes.webshop.product.persistence;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data repository for reservations. Only used by {@link ProductPersistenceAdapter}.
 */
interface ReservationJpaRepository extends JpaRepository<ReservationEntity, UUID> {
}
