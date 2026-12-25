package de.enes.webshop.order.persistence;

import de.enes.webshop.order.model.Order;
import de.enes.webshop.order.port.OrderRepository;
import jakarta.persistence.EntityManager;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Persistence adapter for the {@link OrderRepository} port.
 *
 * <p>Uses the EntityManager directly: the order id is assigned by the domain, so {@code persist}
 * avoids the extra SELECT that Spring Data's {@code save} would issue for a non-null id.
 */
@Repository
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
        } else {
            existing.update(order);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Order> findById(final UUID id) {
        return Optional.ofNullable(entityManager.find(OrderEntity.class, id)).map(OrderEntity::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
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
