package de.enes.webshop.payment.persistence;

import de.enes.webshop.payment.model.Payment;
import de.enes.webshop.payment.port.PaymentRepository;
import jakarta.persistence.EntityManager;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Persistence adapter for the {@link PaymentRepository} port.
 */
@Component
class PaymentPersistenceAdapter implements PaymentRepository {

    private final PaymentJpaRepository payments;
    private final EntityManager entityManager;

    PaymentPersistenceAdapter(final PaymentJpaRepository payments, final EntityManager entityManager) {
        this.payments = payments;
        this.entityManager = entityManager;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Payment> findByOrderId(final UUID orderId) {
        return payments.findByOrderId(orderId).map(PaymentEntity::toDomain);
    }

    @Override
    @Transactional
    public void save(final Payment payment) {
        // the id is new and assigned by the domain: persist avoids the SELECT of Spring Data's save
        entityManager.persist(new PaymentEntity(payment));
    }
}
