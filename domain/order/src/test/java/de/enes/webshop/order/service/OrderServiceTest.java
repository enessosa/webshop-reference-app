package de.enes.webshop.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import de.enes.webshop.order.model.CancellationReason;
import de.enes.webshop.order.model.CartItem;
import de.enes.webshop.order.model.Checkout;
import de.enes.webshop.order.model.IdempotencyKeyConflictException;
import de.enes.webshop.order.model.InvalidCartException;
import de.enes.webshop.order.model.Order;
import de.enes.webshop.order.model.OrderConfirmed;
import de.enes.webshop.order.model.OrderLine;
import de.enes.webshop.order.model.OrderStatus;
import de.enes.webshop.order.model.ShippingAddress;
import de.enes.webshop.order.port.OrderEventPublisher;
import de.enes.webshop.order.port.OrderRepository;
import de.enes.webshop.order.port.PaymentPort;
import de.enes.webshop.order.port.ProductCatalogPort;
import de.enes.webshop.order.port.StockReservationPort;
import de.enes.webshop.order.port.Transactions;
import de.enes.webshop.shared.Money;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/**
 * Tests the checkout with in-memory ports, without any framework.
 */
class OrderServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-06T10:00:00Z");
    private static final ShippingAddress ADDRESS =
            new ShippingAddress("Erika Mustermann", "Lothstraße 64", "80335", "München", "DE");
    private static final Checkout CHECKOUT =
            new Checkout(List.of(new CartItem(1, 2), new CartItem(2, 1)), ADDRESS);

    private final FakeTransactions transactions = new FakeTransactions();
    private final InMemoryOrders orders = new InMemoryOrders(transactions);
    private final FakeCatalog catalog = new FakeCatalog(Map.of(1L, Money.euros("10.00"), 2L, Money.euros("5.50")));
    private final FakeStock stock = new FakeStock(Map.of(1L, 5, 2L, 1));
    private final FakePayment payment = new FakePayment();
    private final RecordingEvents events = new RecordingEvents(transactions);
    private final AtomicInteger nextId = new AtomicInteger();
    private final OrderService service = new OrderService(orders, catalog, stock, payment, events,
            transactions, Clock.fixed(NOW, ZoneOffset.UTC), () -> new UUID(0, nextId.incrementAndGet()));

    @Test
    void confirmedOrderAndEventAreStoredInOneTransaction() {
        service.checkout("c1", "key-1", CHECKOUT);

        assertThat(orders.savedInTransaction).containsExactly(OrderStatus.CONFIRMED);
        assertThat(events.publishedInTransaction).isOne();
    }

    // --- the five cases of the specification ---

    @Test
    void successfulCheckoutConfirmsOrderReducesStockAndPublishesEvent() {
        Order order = service.checkout("c1", "key-1", CHECKOUT);

        assertThat(order.status()).isEqualTo(OrderStatus.CONFIRMED);
        assertThat(order.cancellationReason()).isNull();
        assertThat(order.totalPrice()).isEqualTo(Money.euros("25.50"));
        assertThat(order.lines()).containsExactly(
                new OrderLine(1, 2, Money.euros("10.00")), new OrderLine(2, 1, Money.euros("5.50")));
        assertThat(stock.available(1)).isEqualTo(3);
        assertThat(stock.available(2)).isZero();
        assertThat(payment.paid).containsExactly(order.id());
        assertThat(events.published).containsExactly(new OrderConfirmed(order.id(), "c1", ADDRESS, NOW));
        assertThat(orders.findById(order.id())).contains(order);
    }

    @Test
    void notEnoughStockCancelsOrderAndReservesNothing() {
        Order order = service.checkout("c1", "key-1",
                new Checkout(List.of(new CartItem(1, 2), new CartItem(2, 2)), ADDRESS));

        assertThat(order.status()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(order.cancellationReason()).isEqualTo(CancellationReason.OUT_OF_STOCK);
        assertThat(stock.available(1)).isEqualTo(5);
        assertThat(stock.available(2)).isEqualTo(1);
        assertThat(payment.paid).isEmpty();
        assertThat(events.published).isEmpty();
        assertThat(orders.findById(order.id())).contains(order);
    }

    @Test
    void declinedPaymentCancelsOrderAndReleasesReservation() {
        payment.authorize = false;

        Order order = service.checkout("c1", "key-1", CHECKOUT);

        assertThat(order.status()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(order.cancellationReason()).isEqualTo(CancellationReason.PAYMENT_DECLINED);
        assertThat(stock.released).containsExactly(order.id());
        assertThat(stock.available(1)).isEqualTo(5);
        assertThat(stock.available(2)).isEqualTo(1);
        assertThat(events.published).isEmpty();
        assertThat(orders.findById(order.id())).contains(order);
    }

    @Test
    void sameIdempotencyKeyTwiceCreatesOneOrderAndOnePayment() {
        Order first = service.checkout("c1", "key-1", CHECKOUT);
        Order second = service.checkout("c1", "key-1",
                new Checkout(List.of(new CartItem(2, 1), new CartItem(1, 2)), ADDRESS));

        assertThat(second).isEqualTo(first);
        assertThat(orders.count()).isEqualTo(1);
        assertThat(payment.paid).hasSize(1);
        assertThat(events.published).hasSize(1);
        assertThat(stock.available(1)).isEqualTo(3);
    }

    @Test
    void sameIdempotencyKeyWithDifferentContentIsRejected() {
        service.checkout("c1", "key-1", CHECKOUT);

        assertThatThrownBy(() -> service.checkout("c1", "key-1",
                new Checkout(List.of(new CartItem(1, 1)), ADDRESS)))
                .isInstanceOf(IdempotencyKeyConflictException.class);
        assertThatThrownBy(() -> service.checkout("c1", "key-1",
                new Checkout(CHECKOUT.items(), new ShippingAddress("Max", "Weg 1", "12345", "Berlin", "DE"))))
                .isInstanceOf(IdempotencyKeyConflictException.class);
        assertThat(orders.count()).isEqualTo(1);
    }

    // --- further rules ---

    @Test
    void idempotencyKeyIsScopedToTheCustomer() {
        Order first = service.checkout("c1", "key-1", new Checkout(List.of(new CartItem(1, 1)), ADDRESS));
        Order second = service.checkout("c2", "key-1", new Checkout(List.of(new CartItem(1, 1)), ADDRESS));

        assertThat(second.id()).isNotEqualTo(first.id());
        assertThat(orders.count()).isEqualTo(2);
    }

    @Test
    void customerCanOnlyReadOwnOrders() {
        Order order = service.checkout("c1", "key-1", CHECKOUT);

        assertThat(service.findOrder(order.id(), "c1")).contains(order);
        assertThat(service.findOrder(order.id(), "c2")).isEmpty();
        assertThat(service.findOrder(UUID.randomUUID(), "c1")).isEmpty();
    }

    @Test
    void rejectsInvalidCheckouts() {
        assertInvalid(new Checkout(List.of(), ADDRESS), "The cart is empty");
        assertInvalid(new Checkout(List.of(new CartItem(1, 0)), ADDRESS), "Quantity of product 1 must be at least 1");
        assertInvalid(new Checkout(List.of(new CartItem(1, 1), new CartItem(1, 2)), ADDRESS),
                "Product 1 appears more than once");
        assertInvalid(new Checkout(List.of(new CartItem(99, 1)), ADDRESS), "Product 99 does not exist");
        assertInvalid(new Checkout(List.of(new CartItem(1, 1)), null), "The shipping address is incomplete");
        assertInvalid(new Checkout(List.of(new CartItem(1, 1)), new ShippingAddress("A", " ", "1", "B", "DE")),
                "The shipping address is incomplete");
        assertThatThrownBy(() -> service.checkout("c1", " ", CHECKOUT))
                .isInstanceOf(InvalidCartException.class).hasMessage("The idempotency key is missing");
        assertThatThrownBy(() -> service.checkout("c1", "k".repeat(65), CHECKOUT))
                .isInstanceOf(InvalidCartException.class);
        assertThat(orders.count()).isZero();
    }

    @Test
    void orderKeepsItsInvariants() {
        List<OrderLine> lines = List.of(new OrderLine(1, 2, Money.euros("10.00")));
        Order pending = Order.pending(UUID.randomUUID(), "c1", lines, ADDRESS, "k", NOW);

        assertThat(pending.totalPrice()).isEqualTo(Money.euros("20.00"));
        assertThatIllegalArgumentException().isThrownBy(() -> new Order(pending.id(), "c1", lines,
                Money.euros("1.00"), ADDRESS, OrderStatus.PENDING, null, "k", NOW));
        assertThatIllegalArgumentException().isThrownBy(() -> Order.pending(pending.id(), "c1", List.of(),
                ADDRESS, "k", NOW));
        assertThatIllegalArgumentException().isThrownBy(() -> new OrderLine(1, 0, Money.euros("1.00")));
        assertThatIllegalStateException().isThrownBy(() -> pending.confirm().cancel(CancellationReason.OUT_OF_STOCK));
    }

    private void assertInvalid(final Checkout checkout, final String message) {
        assertThatThrownBy(() -> service.checkout("c1", "key-" + nextId.incrementAndGet(), checkout))
                .isInstanceOf(InvalidCartException.class)
                .hasMessage(message);
    }

    // --- in-memory ports ---

    /** Only marks whether a transaction is open; the fakes record whether they were called inside one. */
    private static final class FakeTransactions implements Transactions {
        private boolean open;

        @Override
        public void inTransaction(final Runnable work) {
            open = true;
            try {
                work.run();
            } finally {
                open = false;
            }
        }
    }

    private static final class InMemoryOrders implements OrderRepository {
        private final Map<UUID, Order> orders = new HashMap<>();
        private final FakeTransactions transactions;
        private final List<OrderStatus> savedInTransaction = new ArrayList<>();

        InMemoryOrders(final FakeTransactions transactions) {
            this.transactions = transactions;
        }

        int count() {
            return orders.size();
        }

        @Override
        public void save(final Order order) {
            if (transactions.open) {
                savedInTransaction.add(order.status());
            }
            orders.put(order.id(), order);
        }

        @Override
        public Optional<Order> findById(final UUID id) {
            return Optional.ofNullable(orders.get(id));
        }

        @Override
        public Optional<Order> findByIdempotencyKey(final String customerId, final String idempotencyKey) {
            return orders.values().stream()
                    .filter(o -> o.customerId().equals(customerId) && o.idempotencyKey().equals(idempotencyKey))
                    .findFirst();
        }
    }

    private record FakeCatalog(Map<Long, Money> prices) implements ProductCatalogPort {
        @Override
        public Map<Long, Money> prices(final Collection<Long> productIds) {
            Map<Long, Money> found = new HashMap<>();
            productIds.stream().filter(prices::containsKey).forEach(id -> found.put(id, prices.get(id)));
            return found;
        }
    }

    private static final class FakeStock implements StockReservationPort {
        private final Map<Long, Integer> available;
        private final Map<UUID, List<CartItem>> reserved = new HashMap<>();
        private final List<UUID> released = new ArrayList<>();

        FakeStock(final Map<Long, Integer> available) {
            this.available = new HashMap<>(available);
        }

        int available(final long productId) {
            return available.get(productId);
        }

        @Override
        public boolean reserve(final UUID orderId, final List<CartItem> items) {
            boolean enough = items.stream().allMatch(i -> available.getOrDefault(i.productId(), 0) >= i.quantity());
            if (!enough) {
                return false;
            }
            items.forEach(i -> available.merge(i.productId(), -i.quantity(), Integer::sum));
            reserved.put(orderId, items);
            return true;
        }

        @Override
        public void release(final UUID orderId) {
            List<CartItem> items = reserved.remove(orderId);
            if (items != null) {
                items.forEach(i -> available.merge(i.productId(), i.quantity(), Integer::sum));
                released.add(orderId);
            }
        }
    }

    private static final class FakePayment implements PaymentPort {
        private final Set<UUID> paid = new HashSet<>();
        private boolean authorize = true;

        @Override
        public boolean pay(final UUID orderId, final Money amount) {
            if (authorize) {
                paid.add(orderId);
            }
            return authorize;
        }
    }

    private static final class RecordingEvents implements OrderEventPublisher {
        private final List<OrderConfirmed> published = new ArrayList<>();
        private final FakeTransactions transactions;
        private int publishedInTransaction;

        RecordingEvents(final FakeTransactions transactions) {
            this.transactions = transactions;
        }

        @Override
        public void publish(final OrderConfirmed event) {
            if (transactions.open) {
                publishedInTransaction++;
            }
            published.add(event);
        }
    }
}
