package de.enes.webshop.order.port;

import de.enes.webshop.order.model.CartItem;
import java.util.List;
import java.util.UUID;

/**
 * Port to the product domain: reserves and releases stock for an order.
 *
 * <p>Implemented per variant: in the modulith in-process, in the microservices via HTTP.
 * Both operations are idempotent per order, so they may be retried.
 */
public interface StockReservationPort {

    /**
     * Reserves the items for the order, all or nothing.
     *
     * @param orderId the order the reservation belongs to
     * @param items   the items to reserve
     * @return true if everything is reserved, false if a product has not enough stock (then nothing is reserved)
     */
    boolean reserve(UUID orderId, List<CartItem> items);

    /**
     * Releases the reservation of the order (compensation). Does nothing if there is none.
     *
     * @param orderId the order whose reservation is released
     */
    void release(UUID orderId);
}
