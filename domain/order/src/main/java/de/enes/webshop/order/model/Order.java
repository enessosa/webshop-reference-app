package de.enes.webshop.order.model;

import de.enes.webshop.shared.Money;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * An order of a customer. It is the body of the responses of {@code /orders}.
 *
 * <p>Invariants: at least one line, total price = sum of the lines, a cancellation reason
 * if and only if the order is cancelled.
 *
 * @param id                 the id of the order
 * @param customerId         the customer who placed the order
 * @param lines              the ordered positions with their prices at the time of the order
 * @param totalPrice         the sum of all lines
 * @param shippingAddress    where the order is shipped to
 * @param status             the status of the order
 * @param cancellationReason why the order was cancelled, or {@code null} if it is not cancelled
 * @param idempotencyKey     the key the client sent with the checkout
 * @param createdAt          when the order was placed
 */
public record Order(
        UUID id,
        String customerId,
        List<OrderLine> lines,
        Money totalPrice,
        ShippingAddress shippingAddress,
        OrderStatus status,
        CancellationReason cancellationReason,
        String idempotencyKey,
        Instant createdAt) {

    public Order {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(customerId, "customerId");
        Objects.requireNonNull(shippingAddress, "shippingAddress");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(idempotencyKey, "idempotencyKey");
        Objects.requireNonNull(createdAt, "createdAt");
        lines = List.copyOf(lines);
        if (lines.isEmpty()) {
            throw new IllegalArgumentException("An order needs at least one line");
        }
        if (!totalOf(lines).equals(totalPrice)) {
            throw new IllegalArgumentException("Total price " + totalPrice + " is not the sum of the lines");
        }
        if ((status == OrderStatus.CANCELLED) != (cancellationReason != null)) {
            throw new IllegalArgumentException("Only a cancelled order has a cancellation reason");
        }
    }

    /**
     * Creates a new order with status {@link OrderStatus#PENDING}.
     *
     * @param id              the id of the order
     * @param customerId      the customer
     * @param lines           the positions with their current prices
     * @param shippingAddress where the order is shipped to
     * @param idempotencyKey  the key the client sent with the checkout
     * @param createdAt       when the order is placed
     * @return the pending order
     */
    public static Order pending(final UUID id, final String customerId, final List<OrderLine> lines,
                                final ShippingAddress shippingAddress, final String idempotencyKey,
                                final Instant createdAt) {
        return new Order(id, customerId, lines, totalOf(lines), shippingAddress, OrderStatus.PENDING, null,
                idempotencyKey, createdAt);
    }

    /**
     * Sums up the prices of the given lines.
     *
     * @param lines the lines of an order
     * @return the total price
     */
    public static Money totalOf(final List<OrderLine> lines) {
        return lines.stream().map(OrderLine::lineTotal).reduce(Money.ZERO, Money::plus);
    }

    /**
     * Returns the same order with status {@link OrderStatus#CONFIRMED}.
     *
     * @return the confirmed order
     * @throws IllegalStateException if the order is not pending
     */
    public Order confirm() {
        return withStatus(OrderStatus.CONFIRMED, null);
    }

    /**
     * Returns the same order with status {@link OrderStatus#CANCELLED}.
     *
     * @param reason why the order is cancelled
     * @return the cancelled order
     * @throws IllegalStateException if the order is not pending
     */
    public Order cancel(final CancellationReason reason) {
        return withStatus(OrderStatus.CANCELLED, Objects.requireNonNull(reason, "reason"));
    }

    /**
     * Checks whether the order belongs to the given customer.
     *
     * @param customer the id of the customer
     * @return true if the customer placed this order
     */
    public boolean belongsTo(final String customer) {
        return customerId.equals(customer);
    }

    /**
     * Checks whether the order was created from a checkout with the same content: the same
     * products and quantities (in any order) and the same shipping address.
     *
     * @param checkout the checkout to compare with
     * @return true if the content is the same
     */
    public boolean matches(final Checkout checkout) {
        Map<Long, Integer> ordered = lines.stream()
                .collect(Collectors.toMap(OrderLine::productId, OrderLine::quantity));
        Map<Long, Integer> requested = checkout.items().stream()
                .collect(Collectors.toMap(CartItem::productId, CartItem::quantity, Integer::sum));
        return ordered.equals(requested) && shippingAddress.equals(checkout.shippingAddress());
    }

    private Order withStatus(final OrderStatus newStatus, final CancellationReason reason) {
        if (status != OrderStatus.PENDING) {
            throw new IllegalStateException("Order " + id + " is " + status + ", not PENDING");
        }
        return new Order(id, customerId, lines, totalPrice, shippingAddress, newStatus, reason, idempotencyKey,
                createdAt);
    }
}
