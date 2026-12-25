package de.enes.webshop.payment.model;

import de.enes.webshop.shared.Money;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * The payment of an order. There is at most one payment per order.
 *
 * @param id        the id of the payment
 * @param orderId   the paid order
 * @param amount    the amount
 * @param status    whether the payment was authorised or declined
 * @param createdAt when the payment was carried out
 */
public record Payment(UUID id, UUID orderId, Money amount, PaymentStatus status, Instant createdAt) {

    public Payment {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(orderId, "orderId");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(createdAt, "createdAt");
    }

    /**
     * Checks whether the payment was authorised.
     *
     * @return true if the status is {@link PaymentStatus#AUTHORIZED}
     */
    public boolean isAuthorized() {
        return status == PaymentStatus.AUTHORIZED;
    }
}
