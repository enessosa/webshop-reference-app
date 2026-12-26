package de.enes.webshop.product.config;

import de.enes.webshop.product.model.Reservation;
import de.enes.webshop.product.model.ReservationItem;
import de.enes.webshop.product.port.ProductRepository;
import de.enes.webshop.product.port.ReservationRepository;
import de.enes.webshop.product.port.StockRepository;
import de.enes.webshop.product.service.ProductService;
import java.util.List;
import java.util.UUID;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Wires the framework-free product service with the Spring adapters behind its ports.
 *
 * <p>{@code reserve} and {@code release} each need one transaction, so that the stock locked by
 * {@link StockRepository#lockAll} stays locked until it is stored. The domain must not carry
 * {@code @Transactional}, so the transactions are added here by overriding the two methods, as in
 * the Quarkus variant. A proxy created here at runtime would not work in the native image (V2).
 */
@Configuration
class ProductConfiguration {

    @Bean
    ProductService productService(final ProductRepository products, final StockRepository stock,
                                  final ReservationRepository reservations,
                                  final PlatformTransactionManager transactionManager) {
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        return new ProductService(products, stock, reservations) {
            @Override
            public Reservation reserve(final UUID orderId, final List<ReservationItem> items) {
                return transaction.execute(status -> super.reserve(orderId, items));
            }

            @Override
            public void release(final UUID orderId) {
                transaction.executeWithoutResult(status -> super.release(orderId));
            }
        };
    }
}
