package de.enes.webshop.payment.port;

import de.enes.webshop.payment.model.Payment;
import java.util.Optional;
import java.util.UUID;

/**
 * Port for storing payments. Implemented by the persistence adapter of each variant.
 */
public interface PaymentRepository {

    /**
     * Finds the payment of an order.
     *
     * @param orderId the order
     * @return the payment, or empty if the order was not paid yet
     */
    Optional<Payment> findByOrderId(UUID orderId);

    /**
     * Stores a new payment.
     *
     * @param payment the payment to store
     */
    void save(Payment payment);
}
