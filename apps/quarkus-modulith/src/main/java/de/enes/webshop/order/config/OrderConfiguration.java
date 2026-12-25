package de.enes.webshop.order.config;

import de.enes.webshop.order.port.OrderEventPublisher;
import de.enes.webshop.order.port.OrderRepository;
import de.enes.webshop.order.port.PaymentPort;
import de.enes.webshop.order.port.ProductCatalogPort;
import de.enes.webshop.order.port.StockReservationPort;
import de.enes.webshop.order.port.Transactions;
import de.enes.webshop.order.service.OrderService;
import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;
import java.time.Clock;
import java.util.UUID;

/**
 * Wires the framework-free order service with the Quarkus adapters behind its ports.
 *
 * <p>The checkout deliberately does not run in one transaction: each step (store order, reserve,
 * pay) commits on its own, as it would with separate services. This keeps the comparison
 * with the microservice variant fair and does not hold a connection during the payment delay.
 * Only the last step is atomic: the confirmed order and its event (stored in the Event
 * Publication Registry) are committed together via the port {@link Transactions}.
 */
@Singleton
class OrderConfiguration {

    @Produces
    @Singleton
    OrderService orderService(final OrderRepository orders, final ProductCatalogPort catalog,
                              final StockReservationPort stock, final PaymentPort payment,
                              final OrderEventPublisher events) {
        Transactions transactions = work -> QuarkusTransaction.joiningExisting().run(work);
        return new OrderService(orders, catalog, stock, payment, events, transactions, Clock.systemUTC(),
                UUID::randomUUID);
    }
}
