package de.enes.webshop.product.service;

import de.enes.webshop.product.model.Product;
import de.enes.webshop.product.model.ProductPage;
import de.enes.webshop.product.model.Reservation;
import de.enes.webshop.product.model.Stock;
import de.enes.webshop.product.port.ProductRepository;
import de.enes.webshop.product.port.ReservationRepository;
import de.enes.webshop.product.port.StockRepository;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * In-memory implementations of the product ports for tests without a framework.
 */
final class InMemoryProductRepositories {

    private InMemoryProductRepositories() {
    }

    static final class Products implements ProductRepository {

        private final Map<Long, Product> products = new TreeMap<>();

        void add(final Product product) {
            products.put(product.id(), product);
        }

        @Override
        public Optional<Product> findById(final long id) {
            return Optional.ofNullable(products.get(id));
        }

        @Override
        public List<Product> findAllById(final Collection<Long> ids) {
            return ids.stream().map(products::get).filter(p -> p != null).toList();
        }

        @Override
        public ProductPage findPage(final int page, final int size) {
            return page(product -> true, page, size);
        }

        @Override
        public ProductPage search(final String query, final int page, final int size) {
            String q = query.toLowerCase(Locale.ROOT);
            return page(p -> p.name().toLowerCase(Locale.ROOT).contains(q)
                    || p.description().toLowerCase(Locale.ROOT).contains(q), page, size);
        }

        private ProductPage page(final Predicate<Product> filter, final int page, final int size) {
            List<Product> matching = products.values().stream().filter(filter)
                    .sorted(Comparator.comparingLong(Product::id)).toList();
            List<Product> items = matching.stream().skip((long) page * size).limit(size).toList();
            return new ProductPage(items, page, size, matching.size());
        }
    }

    static final class Stocks implements StockRepository {

        private final Map<Long, Stock> stock = new HashMap<>();

        void put(final long productId, final int available) {
            stock.put(productId, new Stock(productId, available));
        }

        int available(final long productId) {
            return stock.get(productId).available();
        }

        @Override
        public List<Stock> lockAll(final Collection<Long> productIds) {
            return productIds.stream().map(stock::get).filter(s -> s != null).toList();
        }

        @Override
        public void saveAll(final Collection<Stock> changed) {
            changed.forEach(s -> stock.put(s.productId(), s));
        }
    }

    static final class Reservations implements ReservationRepository {

        private final Map<UUID, Reservation> reservations = new HashMap<>();

        int count() {
            return reservations.size();
        }

        @Override
        public Optional<Reservation> findByOrderId(final UUID orderId) {
            return Optional.ofNullable(reservations.get(orderId));
        }

        @Override
        public void save(final Reservation reservation) {
            reservations.put(reservation.orderId(), reservation);
        }
    }
}
