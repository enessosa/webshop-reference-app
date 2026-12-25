package de.enes.webshop.product.service;

import de.enes.webshop.product.model.InsufficientStockException;
import de.enes.webshop.product.model.Product;
import de.enes.webshop.product.model.ProductPage;
import de.enes.webshop.product.model.Reservation;
import de.enes.webshop.product.model.ReservationItem;
import de.enes.webshop.product.model.ReservationStatus;
import de.enes.webshop.product.model.Stock;
import de.enes.webshop.product.port.ProductRepository;
import de.enes.webshop.product.port.ReservationRepository;
import de.enes.webshop.product.port.StockRepository;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Business logic of the product domain. Identical in all variants; only the adapters behind the ports change.
 *
 * <p>The caller provides the transaction: {@link #reserve} and {@link #release} must run in one
 * transaction each, so that the stock locked by {@link StockRepository#lockAll} stays locked until
 * the changes are stored.
 */
public class ProductService {

    /** Number of products per page. */
    public static final int PAGE_SIZE = 20;

    private final ProductRepository products;
    private final StockRepository stock;
    private final ReservationRepository reservations;

    public ProductService(final ProductRepository products, final StockRepository stock,
                          final ReservationRepository reservations) {
        this.products = products;
        this.stock = stock;
        this.reservations = reservations;
    }

    /**
     * Finds a product.
     *
     * @param id the id of the product
     * @return the product, or empty if there is none
     */
    public Optional<Product> findProduct(final long id) {
        return products.findById(id);
    }

    /**
     * Finds several products, e.g. to look up their current prices. Unknown ids are skipped.
     *
     * @param ids the ids of the products
     * @return the products found
     */
    public List<Product> findProducts(final Collection<Long> ids) {
        return ids.isEmpty() ? List.of() : products.findAllById(ids);
    }

    /**
     * Lists all products page by page.
     *
     * @param page the number of the page, starting at 0
     * @return the page
     */
    public ProductPage listProducts(final int page) {
        return products.findPage(checkPage(page), PAGE_SIZE);
    }

    /**
     * Searches the products by name and description.
     *
     * @param query the text to search for
     * @param page  the number of the page, starting at 0
     * @return the page of matching products
     */
    public ProductPage searchProducts(final String query, final int page) {
        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException("Search query must not be blank");
        }
        return products.search(query.strip(), checkPage(page), PAGE_SIZE);
    }

    /**
     * Reserves stock for an order, all or nothing.
     *
     * <p>Idempotent per order: if the order already has a reservation, that reservation is returned
     * unchanged (even if it was released in the meantime).
     *
     * @param orderId the order to reserve for
     * @param items   the positions, each product at most once
     * @return the reservation with status {@link ReservationStatus#RESERVED}, or the existing one
     * @throws InsufficientStockException if a product does not exist or has not enough stock;
     *                                    nothing is reserved in that case
     */
    public Reservation reserve(final UUID orderId, final List<ReservationItem> items) {
        Optional<Reservation> existing = reservations.findByOrderId(orderId);
        if (existing.isPresent()) {
            return existing.get();
        }
        validate(items);

        Map<Long, Stock> locked = byProductId(stock.lockAll(items.stream().map(ReservationItem::productId).toList()));
        List<Long> missing = items.stream()
                .filter(item -> !locked.containsKey(item.productId())
                        || !locked.get(item.productId()).covers(item.quantity()))
                .map(ReservationItem::productId)
                .toList();
        if (!missing.isEmpty()) {
            throw new InsufficientStockException(missing);
        }

        stock.saveAll(items.stream().map(item -> locked.get(item.productId()).reserve(item.quantity())).toList());
        Reservation reservation = new Reservation(orderId, items, ReservationStatus.RESERVED);
        reservations.save(reservation);
        return reservation;
    }

    /**
     * Gives the reserved stock of an order back (compensation). May be called several times;
     * does nothing if the order has no reservation or it is already released.
     *
     * @param orderId the order whose reservation is released
     */
    public void release(final UUID orderId) {
        Optional<Reservation> existing = reservations.findByOrderId(orderId).filter(Reservation::isReserved);
        if (existing.isEmpty()) {
            return;
        }
        Reservation reservation = existing.get();
        Map<Long, Stock> locked = byProductId(stock.lockAll(
                reservation.items().stream().map(ReservationItem::productId).toList()));
        List<Stock> released = new ArrayList<>();
        for (ReservationItem item : reservation.items()) {
            Stock current = locked.get(item.productId());
            if (current != null) {
                released.add(current.release(item.quantity()));
            }
        }
        stock.saveAll(released);
        reservations.save(reservation.released());
    }

    private static void validate(final List<ReservationItem> items) {
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("A reservation needs at least one item");
        }
        Set<Long> productIds = new HashSet<>();
        for (ReservationItem item : items) {
            if (!productIds.add(item.productId())) {
                throw new IllegalArgumentException("Product " + item.productId() + " appears more than once");
            }
        }
    }

    private static Map<Long, Stock> byProductId(final List<Stock> stock) {
        return stock.stream().collect(Collectors.toMap(Stock::productId, Function.identity()));
    }

    private static int checkPage(final int page) {
        if (page < 0) {
            throw new IllegalArgumentException("Page must not be negative");
        }
        return page;
    }
}
