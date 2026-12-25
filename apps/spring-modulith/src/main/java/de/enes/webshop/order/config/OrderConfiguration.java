package de.enes.webshop.order.config;

import de.enes.webshop.order.port.OrderEventPublisher;
import de.enes.webshop.order.port.OrderRepository;
import de.enes.webshop.order.port.PaymentPort;
import de.enes.webshop.order.port.ProductCatalogPort;
import de.enes.webshop.order.port.StockReservationPort;
import de.enes.webshop.order.port.Transactions;
import de.enes.webshop.order.service.OrderService;
import java.time.Clock;
import java.util.UUID;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Wires the framework-free order service with the Spring adapters behind its ports.
 *
 * <p>The checkout deliberately does not run in one transaction: each step (store order, reserve,
 * pay) commits on its own, as it would with separate services. This keeps the comparison
 * with the microservice variant fair and does not hold a connection during the payment delay.
 * Only the last step is atomic: the confirmed order and its event (stored in the Event
 * Publication Registry) are committed together via the port {@link Transactions}.
 */
@Configuration
class OrderConfiguration {

    @Bean
    OrderService orderService(final OrderRepository orders, final ProductCatalogPort catalog,
                              final StockReservationPort stock, final PaymentPort payment,
                              final OrderEventPublisher events, final PlatformTransactionManager transactionManager) {
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        Transactions transactions = work -> transaction.executeWithoutResult(status -> work.run());
        return new OrderService(orders, catalog, stock, payment, events, transactions, Clock.systemUTC(),
                UUID::randomUUID);
    }
}
