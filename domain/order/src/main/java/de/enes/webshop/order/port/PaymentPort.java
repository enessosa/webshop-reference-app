package de.enes.webshop.order.port;

import de.enes.webshop.shared.Money;
import java.util.UUID;

/**
 * Port to the payment domain: pays for an order.
 *
 * <p>Implemented per variant: in the modulith in-process, in the microservices via HTTP.
 * Idempotent per order, so it may be retried without charging twice.
 */
public interface PaymentPort {

    /**
     * Pays the amount for the order.
     *
     * @param orderId the order to pay for
     * @param amount  the amount to pay
     * @return true if the payment was authorised, false if it was declined
     */
    boolean pay(UUID orderId, Money amount);
}
