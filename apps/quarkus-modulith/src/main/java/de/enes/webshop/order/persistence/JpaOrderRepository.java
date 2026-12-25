package de.enes.webshop.order.persistence;

import de.enes.webshop.order.model.Order;
import de.enes.webshop.order.port.OrderRepository;
import jakarta.inject.Singleton;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistence adapter for the {@link OrderRepository} port. Same queries and transaction
 * boundaries as in the Spring variant.
 */
@Singleton
class JpaOrderRepository implements OrderRepository {

    private final EntityManager entityManager;

    JpaOrderRepository(final EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    @Transactional
    public void save(final Order order) {
        OrderEntity existing = entityManager.find(OrderEntity.class, order.id());
        if (existing == null) {
            entityManager.persist(new OrderEntity(order));
            // flush here, so that a violated unique key (same idempotency key at the same time) is
            // thrown as Hibernate's ConstraintViolationException and not wrapped by the commit
            entityManager.flush();
        } else {
            existing.update(order);
        }
    }

    @Override
    @Transactional
    public Optional<Order> findById(final UUID id) {
        return Optional.ofNullable(entityManager.find(OrderEntity.class, id)).map(OrderEntity::toDomain);
    }

    @Override
    @Transactional
    public Optional<Order> findByIdempotencyKey(final String customerId, final String idempotencyKey) {
        return entityManager.createQuery("""
                        select o from OrderEntity o
                        where o.customerId = :customerId and o.idempotencyKey = :idempotencyKey
                        """, OrderEntity.class)
                .setParameter("customerId", customerId)
                .setParameter("idempotencyKey", idempotencyKey)
                .getResultStream()
                .findFirst()
                .map(OrderEntity::toDomain);
    }
}
