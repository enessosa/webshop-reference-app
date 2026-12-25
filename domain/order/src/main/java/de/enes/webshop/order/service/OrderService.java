package de.enes.webshop.order.service;

import de.enes.webshop.order.model.CancellationReason;
import de.enes.webshop.order.model.CartItem;
import de.enes.webshop.order.model.Checkout;
import de.enes.webshop.order.model.IdempotencyKeyConflictException;
import de.enes.webshop.order.model.InvalidCartException;
import de.enes.webshop.order.model.Order;
import de.enes.webshop.order.model.OrderConfirmed;
import de.enes.webshop.order.model.OrderLine;
import de.enes.webshop.order.model.OrderStatus;
import de.enes.webshop.order.port.OrderEventPublisher;
import de.enes.webshop.order.port.OrderRepository;
import de.enes.webshop.order.port.PaymentPort;
import de.enes.webshop.order.port.ProductCatalogPort;
import de.enes.webshop.order.port.StockReservationPort;
import de.enes.webshop.order.port.Transactions;
import de.enes.webshop.shared.Money;
import java.time.Clock;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Business logic of the order domain. Identical in all variants; only the adapters behind the ports change.
 */
public class OrderService {

    /** Maximum length of an idempotency key. */
    public static final int MAX_IDEMPOTENCY_KEY_LENGTH = 64;

    private final OrderRepository orders;
    private final ProductCatalogPort catalog;
    private final StockReservationPort stock;
    private final PaymentPort payment;
    private final OrderEventPublisher events;
    private final Transactions transactions;
    private final Clock clock;
    private final Supplier<UUID> ids;

    public OrderService(final OrderRepository orders, final ProductCatalogPort catalog,
                        final StockReservationPort stock, final PaymentPort payment,
                        final OrderEventPublisher events, final Transactions transactions,
                        final Clock clock, final Supplier<UUID> ids) {
        this.orders = orders;
        this.catalog = catalog;
        this.stock = stock;
        this.payment = payment;
        this.events = events;
        this.transactions = transactions;
        this.clock = clock;
        this.ids = ids;
    }

    /**
     * Checks out: creates the order, reserves the stock, pays and confirms the order.
     *
     * <ol>
     *   <li>If the customer already used the idempotency key, the existing order is returned.</li>
     *   <li>The current prices are looked up and the order is stored as {@link OrderStatus#PENDING}.</li>
     *   <li>The stock is reserved; if that fails, the order is {@link CancellationReason#OUT_OF_STOCK}.</li>
     *   <li>The order is paid; if that fails, the reservation is released and the order is
     *       {@link CancellationReason#PAYMENT_DECLINED}.</li>
     *   <li>The order is {@link OrderStatus#CONFIRMED} and {@link OrderConfirmed} is published,
     *       both in one transaction.</li>
     * </ol>
     *
     * @param customerId     the customer who checks out
     * @param idempotencyKey the key the client sends to make retries safe
     * @param checkout       the cart and the shipping address
     * @return the order: confirmed, cancelled, or the existing one for the key
     * @throws InvalidCartException             if the checkout is invalid or a product does not exist
     * @throws IdempotencyKeyConflictException if the key was used for a checkout with different content
     */
    public Order checkout(final String customerId, final String idempotencyKey, final Checkout checkout) {
        validateKey(idempotencyKey);
        validate(checkout);

        Optional<Order> existing = orders.findByIdempotencyKey(customerId, idempotencyKey);
        if (existing.isPresent()) {
            if (!existing.get().matches(checkout)) {
                throw new IdempotencyKeyConflictException(idempotencyKey);
            }
            return existing.get();
        }

        Order order = Order.pending(ids.get(), customerId, priced(checkout.items()), checkout.shippingAddress(),
                idempotencyKey, clock.instant());
        orders.save(order);

        if (!stock.reserve(order.id(), checkout.items())) {
            return cancel(order, CancellationReason.OUT_OF_STOCK);
        }
        if (!payment.pay(order.id(), order.totalPrice())) {
            stock.release(order.id());
            return cancel(order, CancellationReason.PAYMENT_DECLINED);
        }

        Order confirmed = order.confirm();
        OrderConfirmed event = new OrderConfirmed(confirmed.id(), customerId, confirmed.shippingAddress(),
                clock.instant());
        transactions.inTransaction(() -> {
            orders.save(confirmed);
            events.publish(event);
        });
        return confirmed;
    }

    /**
     * Returns the order if it belongs to the customer. Orders of other customers are treated as
     * non-existent, so that their ids are not revealed.
     *
     * @param orderId    the id of the order
     * @param customerId the customer asking
     * @return the order, or empty if it does not exist or belongs to someone else
     */
    public Optional<Order> findOrder(final UUID orderId, final String customerId) {
        return orders.findById(orderId).filter(order -> order.belongsTo(customerId));
    }

    private Order cancel(final Order order, final CancellationReason reason) {
        Order cancelled = order.cancel(reason);
        orders.save(cancelled);
        return cancelled;
    }

    private List<OrderLine> priced(final List<CartItem> items) {
        Map<Long, Money> prices = catalog.prices(items.stream().map(CartItem::productId).toList());
        return items.stream().map(item -> {
            Money price = prices.get(item.productId());
            if (price == null) {
                throw new InvalidCartException("Product " + item.productId() + " does not exist");
            }
            return new OrderLine(item.productId(), item.quantity(), price);
        }).toList();
    }

    private static void validateKey(final String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new InvalidCartException("The idempotency key is missing");
        }
        if (idempotencyKey.length() > MAX_IDEMPOTENCY_KEY_LENGTH) {
            throw new InvalidCartException("The idempotency key is longer than " + MAX_IDEMPOTENCY_KEY_LENGTH);
        }
    }

    private static void validate(final Checkout checkout) {
        if (checkout.items().isEmpty()) {
            throw new InvalidCartException("The cart is empty");
        }
        Set<Long> productIds = new HashSet<>();
        for (CartItem item : checkout.items()) {
            if (item == null) {
                throw new InvalidCartException("The cart contains an empty item");
            }
            if (item.quantity() < 1) {
                throw new InvalidCartException("Quantity of product " + item.productId() + " must be at least 1");
            }
            if (!productIds.add(item.productId())) {
                throw new InvalidCartException("Product " + item.productId() + " appears more than once");
            }
        }
        if (checkout.shippingAddress() == null || !checkout.shippingAddress().hasAllFields()) {
            throw new InvalidCartException("The shipping address is incomplete");
        }
    }
}
