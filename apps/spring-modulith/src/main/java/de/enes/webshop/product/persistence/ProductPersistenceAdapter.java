package de.enes.webshop.product.persistence;

import de.enes.webshop.product.model.Product;
import de.enes.webshop.product.model.ProductPage;
import de.enes.webshop.product.model.Reservation;
import de.enes.webshop.product.model.Stock;
import de.enes.webshop.product.port.ProductRepository;
import de.enes.webshop.product.port.ReservationRepository;
import de.enes.webshop.product.port.StockRepository;
import jakarta.persistence.EntityManager;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Persistence adapter for the ports of the product domain.
 */
@Component
class ProductPersistenceAdapter implements ProductRepository, StockRepository, ReservationRepository {

    private static final Sort BY_ID = Sort.by("id");

    private final ProductJpaRepository products;
    private final StockJpaRepository stock;
    private final ReservationJpaRepository reservations;
    private final EntityManager entityManager;

    ProductPersistenceAdapter(final ProductJpaRepository products,
                              final StockJpaRepository stock,
                              final ReservationJpaRepository reservations,
                              final EntityManager entityManager) {
        this.products = products;
        this.stock = stock;
        this.reservations = reservations;
        this.entityManager = entityManager;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Product> findById(final long id) {
        return products.findById(id).map(ProductEntity::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Product> findAllById(final Collection<Long> ids) {
        return products.findAllById(ids).stream().map(ProductEntity::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ProductPage findPage(final int page, final int size) {
        return toPage(products.findAll(PageRequest.of(page, size, BY_ID)), page, size);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductPage search(final String query, final int page, final int size) {
        return toPage(products.search(query, PageRequest.of(page, size, BY_ID)), page, size);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public List<Stock> lockAll(final Collection<Long> productIds) {
        return stock.lockAll(productIds).stream().map(StockEntity::toDomain).toList();
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void saveAll(final Collection<Stock> changed) {
        // the rows were loaded and locked by lockAll in the same transaction, so they are managed:
        // find takes them from the persistence context without another query
        changed.forEach(s -> entityManager.find(StockEntity.class, s.productId()).update(s));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Reservation> findByOrderId(final UUID orderId) {
        return reservations.findById(orderId).map(ReservationEntity::toDomain);
    }

    @Override
    @Transactional
    public void save(final Reservation reservation) {
        // persist instead of Spring Data's save: the id is assigned by the domain, and save would
        // issue another SELECT to tell a new from an existing reservation
        reservations.findById(reservation.orderId()).ifPresentOrElse(
                entity -> entity.update(reservation),
                () -> entityManager.persist(new ReservationEntity(reservation)));
    }

    private static ProductPage toPage(final Page<ProductEntity> page, final int number, final int size) {
        return new ProductPage(page.map(ProductEntity::toDomain).getContent(), number, size, page.getTotalElements());
    }
}
