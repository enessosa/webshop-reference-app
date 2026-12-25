package de.enes.webshop.order.port;

import de.enes.webshop.order.model.Order;
import java.util.Optional;
import java.util.UUID;

/**
 * Port for storing orders. Implemented by the persistence adapter of each variant.
 */
public interface OrderRepository {

    /**
     * Stores a new order or the new state of an existing one.
     *
     * @param order the order to store
     */
    void save(Order order);

    /**
     * Finds an order by its id.
     *
     * @param id the id of the order
     * @return the order, or empty if there is none
     */
    Optional<Order> findById(UUID id);

    /**
     * Finds the order a customer placed with the given idempotency key.
     *
     * @param customerId     the customer
     * @param idempotencyKey the key of the checkout
     * @return the order, or empty if the customer has not used the key yet
     */
    Optional<Order> findByIdempotencyKey(String customerId, String idempotencyKey);
}
