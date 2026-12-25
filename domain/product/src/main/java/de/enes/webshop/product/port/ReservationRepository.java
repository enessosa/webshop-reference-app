package de.enes.webshop.product.port;

import de.enes.webshop.product.model.Reservation;
import java.util.Optional;
import java.util.UUID;

/**
 * Port for stock reservations. Implemented by the persistence adapter of each variant.
 */
public interface ReservationRepository {

    /**
     * Finds the reservation of an order.
     *
     * @param orderId the order
     * @return the reservation, or empty if there is none
     */
    Optional<Reservation> findByOrderId(UUID orderId);

    /**
     * Stores a new or changed reservation.
     *
     * @param reservation the reservation to store
     */
    void save(Reservation reservation);
}
