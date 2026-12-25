package de.enes.webshop.payment.persistence;

import de.enes.webshop.payment.model.Payment;
import de.enes.webshop.payment.port.PaymentRepository;
import jakarta.inject.Singleton;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistence adapter for the {@link PaymentRepository} port.
 */
@Singleton
class PaymentPersistenceAdapter implements PaymentRepository {

    private final EntityManager entityManager;

    PaymentPersistenceAdapter(final EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    @Transactional
    public Optional<Payment> findByOrderId(final UUID orderId) {
        return entityManager.createQuery("select p from PaymentEntity p where p.orderId = :orderId",
                        PaymentEntity.class)
                .setParameter("orderId", orderId)
                .getResultStream()
                .findFirst()
                .map(PaymentEntity::toDomain);
    }

    @Override
    @Transactional
    public void save(final Payment payment) {
        entityManager.persist(new PaymentEntity(payment));
    }
}
