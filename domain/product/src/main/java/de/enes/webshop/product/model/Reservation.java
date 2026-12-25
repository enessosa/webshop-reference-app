package de.enes.webshop.product.model;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * The stock reserved for one order. There is at most one reservation per order.
 *
 * @param orderId the order the stock is reserved for
 * @param items   the reserved positions
 * @param status  whether the stock is still reserved
 */
public record Reservation(UUID orderId, List<ReservationItem> items, ReservationStatus status) {

    public Reservation {
        Objects.requireNonNull(orderId, "orderId");
        Objects.requireNonNull(status, "status");
        items = List.copyOf(items);
    }

    /**
     * Returns the same reservation with status {@link ReservationStatus#RELEASED}.
     *
     * @return the released reservation
     */
    public Reservation released() {
        return new Reservation(orderId, items, ReservationStatus.RELEASED);
    }

    /**
     * Checks whether the stock is still reserved.
     *
     * @return true if the status is {@link ReservationStatus#RESERVED}
     */
    public boolean isReserved() {
        return status == ReservationStatus.RESERVED;
    }
}
