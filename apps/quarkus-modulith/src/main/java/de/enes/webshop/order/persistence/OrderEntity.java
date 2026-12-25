package de.enes.webshop.order.persistence;

import de.enes.webshop.order.model.CancellationReason;
import de.enes.webshop.order.model.Order;
import de.enes.webshop.order.model.OrderLine;
import de.enes.webshop.order.model.OrderStatus;
import de.enes.webshop.order.model.ShippingAddress;
import de.enes.webshop.shared.Money;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * JPA mapping of an order (tables {@code orders} and {@code order_line}). Only used inside the
 * persistence adapter.
 */
@Entity
@Table(name = "orders")
class OrderEntity {

    @Id
    private UUID id;

    @Column(name = "customer_id", nullable = false)
    private String customerId;

    @Column(name = "idempotency_key", nullable = false)
    private String idempotencyKey;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "order_line", joinColumns = @JoinColumn(name = "order_id"))
    @OrderColumn(name = "line_no")
    private List<Line> lines = new ArrayList<>();

    @Column(name = "total_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalPrice;

    @Column(name = "ship_name", nullable = false)
    private String shipName;

    @Column(name = "ship_street", nullable = false)
    private String shipStreet;

    @Column(name = "ship_postal_code", nullable = false)
    private String shipPostalCode;

    @Column(name = "ship_city", nullable = false)
    private String shipCity;

    @Column(name = "ship_country", nullable = false)
    private String shipCountry;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "cancellation_reason")
    private CancellationReason cancellationReason;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected OrderEntity() {
        // for JPA
    }

    OrderEntity(final Order order) {
        ShippingAddress address = order.shippingAddress();
        this.id = order.id();
        this.customerId = order.customerId();
        this.idempotencyKey = order.idempotencyKey();
        this.lines = new ArrayList<>(order.lines().stream().map(Line::new).toList());
        this.totalPrice = order.totalPrice().amount();
        this.shipName = address.name();
        this.shipStreet = address.street();
        this.shipPostalCode = address.postalCode();
        this.shipCity = address.city();
        this.shipCountry = address.country();
        update(order);
        this.createdAt = order.createdAt();
    }

    /** Takes over what can change after the order was created: the status. */
    void update(final Order order) {
        this.status = order.status();
        this.cancellationReason = order.cancellationReason();
    }

    Order toDomain() {
        return new Order(id, customerId, lines.stream().map(Line::toDomain).toList(), Money.euros(totalPrice),
                new ShippingAddress(shipName, shipStreet, shipPostalCode, shipCity, shipCountry),
                status, cancellationReason, idempotencyKey, createdAt);
    }

    @Embeddable
    static class Line {

        @Column(name = "product_id", nullable = false)
        private long productId;

        @Column(nullable = false)
        private int quantity;

        @Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
        private BigDecimal unitPrice;

        protected Line() {
            // for JPA
        }

        Line(final OrderLine line) {
            this.productId = line.productId();
            this.quantity = line.quantity();
            this.unitPrice = line.unitPrice().amount();
        }

        OrderLine toDomain() {
            return new OrderLine(productId, quantity, Money.euros(unitPrice));
        }
    }
}
