package de.enes.webshop.product.persistence;

import de.enes.webshop.product.model.Reservation;
import de.enes.webshop.product.model.ReservationItem;
import de.enes.webshop.product.model.ReservationStatus;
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
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * JPA mapping of a stock reservation (tables {@code reservation} and {@code reservation_item}).
 */
@Entity
@Table(name = "reservation")
class ReservationEntity {

    @Id
    @Column(name = "order_id")
    private UUID orderId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReservationStatus status;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "reservation_item", joinColumns = @JoinColumn(name = "order_id"))
    @OrderColumn(name = "line_no")
    private List<Item> items = new ArrayList<>();

    protected ReservationEntity() {
        // for JPA
    }

    ReservationEntity(final Reservation reservation) {
        this.orderId = reservation.orderId();
        this.status = reservation.status();
        this.items = new ArrayList<>(reservation.items().stream().map(Item::new).toList());
    }

    void update(final Reservation reservation) {
        this.status = reservation.status();
    }

    Reservation toDomain() {
        return new Reservation(orderId, items.stream().map(Item::toDomain).toList(), status);
    }

    @Embeddable
    static class Item {

        @Column(name = "product_id", nullable = false)
        private long productId;

        @Column(nullable = false)
        private int quantity;

        protected Item() {
            // for JPA
        }

        Item(final ReservationItem item) {
            this.productId = item.productId();
            this.quantity = item.quantity();
        }

        ReservationItem toDomain() {
            return new ReservationItem(productId, quantity);
        }
    }
}
