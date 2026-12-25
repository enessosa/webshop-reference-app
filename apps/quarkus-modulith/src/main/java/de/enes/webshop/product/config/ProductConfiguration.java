package de.enes.webshop.product.config;

import de.enes.webshop.product.model.Reservation;
import de.enes.webshop.product.model.ReservationItem;
import de.enes.webshop.product.port.ProductRepository;
import de.enes.webshop.product.port.ReservationRepository;
import de.enes.webshop.product.port.StockRepository;
import de.enes.webshop.product.service.ProductService;
import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;
import java.util.List;
import java.util.UUID;

/**
 * Wires the framework-free product service with the Quarkus adapters behind its ports.
 *
 * <p>{@code reserve} and {@code release} each need one transaction, so that the stock locked by
 * {@link StockRepository#lockAll} stays locked until it is stored. The domain must not carry
 * {@code @Transactional}, so the transactions are added here by overriding the two methods
 * (the Spring variant uses a proxy for the same purpose).
 */
@Singleton
class ProductConfiguration {

    @Produces
    @Singleton
    ProductService productService(final ProductRepository products, final StockRepository stock,
                                  final ReservationRepository reservations) {
        return new ProductService(products, stock, reservations) {
            @Override
            public Reservation reserve(final UUID orderId, final List<ReservationItem> items) {
                return QuarkusTransaction.joiningExisting().call(() -> super.reserve(orderId, items));
            }

            @Override
            public void release(final UUID orderId) {
                QuarkusTransaction.joiningExisting().run(() -> super.release(orderId));
            }
        };
    }
}
