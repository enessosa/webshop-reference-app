package de.enes.webshop.product.persistence;

import de.enes.webshop.product.model.Product;
import de.enes.webshop.product.model.ProductPage;
import de.enes.webshop.product.model.Reservation;
import de.enes.webshop.product.model.Stock;
import de.enes.webshop.product.port.ProductRepository;
import de.enes.webshop.product.port.ReservationRepository;
import de.enes.webshop.product.port.StockRepository;
import jakarta.inject.Singleton;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.TypedQuery;
import jakarta.transaction.Transactional;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Persistence adapter for the ports of the product domain.
 *
 * <p>Issues the same SQL as the Spring variant does with Spring Data, including its paging rule:
 * the count query is skipped when the page already shows that it is the last one.
 */
@Singleton
class ProductPersistenceAdapter implements ProductRepository, StockRepository, ReservationRepository {

    private static final String SEARCH = """
            where lower(p.name) like lower(concat('%', :query, '%'))
               or lower(p.description) like lower(concat('%', :query, '%'))
            """;

    private final EntityManager entityManager;

    ProductPersistenceAdapter(final EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    @Transactional
    public Optional<Product> findById(final long id) {
        return Optional.ofNullable(entityManager.find(ProductEntity.class, id)).map(ProductEntity::toDomain);
    }

    @Override
    @Transactional
    public List<Product> findAllById(final Collection<Long> ids) {
        return entityManager.createQuery("select p from ProductEntity p where p.id in :ids", ProductEntity.class)
                .setParameter("ids", ids)
                .getResultStream()
                .map(ProductEntity::toDomain)
                .toList();
    }

    @Override
    @Transactional
    public ProductPage findPage(final int page, final int size) {
        return page(entityManager.createQuery("select p from ProductEntity p order by p.id", ProductEntity.class),
                () -> entityManager.createQuery("select count(p) from ProductEntity p", Long.class).getSingleResult(),
                page, size);
    }

    @Override
    @Transactional
    public ProductPage search(final String query, final int page, final int size) {
        return page(entityManager.createQuery("select p from ProductEntity p " + SEARCH + " order by p.id",
                        ProductEntity.class).setParameter("query", query),
                () -> entityManager.createQuery("select count(p) from ProductEntity p " + SEARCH, Long.class)
                        .setParameter("query", query).getSingleResult(),
                page, size);
    }

    /** Locks the rows in a fixed order (by product id), so that concurrent reservations cannot deadlock. */
    @Override
    @Transactional(Transactional.TxType.MANDATORY)
    public List<Stock> lockAll(final Collection<Long> productIds) {
        return entityManager.createQuery("select s from StockEntity s where s.productId in :ids order by s.productId",
                        StockEntity.class)
                .setParameter("ids", productIds)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getResultStream()
                .map(StockEntity::toDomain)
                .toList();
    }

    @Override
    @Transactional(Transactional.TxType.MANDATORY)
    public void saveAll(final Collection<Stock> changed) {
        // the rows were loaded and locked by lockAll in the same transaction, so they are managed:
        // find takes them from the persistence context without another query
        changed.forEach(s -> entityManager.find(StockEntity.class, s.productId()).update(s));
    }

    @Override
    @Transactional
    public Optional<Reservation> findByOrderId(final UUID orderId) {
        return Optional.ofNullable(entityManager.find(ReservationEntity.class, orderId))
                .map(ReservationEntity::toDomain);
    }

    @Override
    @Transactional
    public void save(final Reservation reservation) {
        ReservationEntity existing = entityManager.find(ReservationEntity.class, reservation.orderId());
        if (existing == null) {
            entityManager.persist(new ReservationEntity(reservation));
        } else {
            existing.update(reservation);
        }
    }

    private static ProductPage page(final TypedQuery<ProductEntity> query, final Supplier<Long> count,
                                    final int page, final int size) {
        int offset = Math.multiplyExact(page, size);
        List<Product> items = query.setFirstResult(offset).setMaxResults(size)
                .getResultStream().map(ProductEntity::toDomain).toList();
        return new ProductPage(items, page, size, total(offset, size, items.size(), count));
    }

    /** Same rule as Spring Data's {@code PageableExecutionUtils.getPage}. */
    private static long total(final int offset, final int size, final int found, final Supplier<Long> count) {
        if (offset == 0 && found < size) {
            return found;
        }
        if (found != 0 && found < size) {
            return (long) offset + found;
        }
        return count.get();
    }
}
