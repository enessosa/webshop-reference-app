package de.enes.webshop.payment.port;

import de.enes.webshop.shared.Money;
import java.util.UUID;

/**
 * Port to the external payment provider. In the reference application the provider is simulated by
 * the adapter (fixed processing time {@code PAYMENT_DELAY_MS}); the domain does not know about that.
 */
public interface PaymentProviderPort {

    /**
     * Asks the provider to authorise the amount.
     *
     * @param orderId the order to pay for, as reference for the provider
     * @param amount  the amount
     * @return true if the provider authorised the amount
     */
    boolean authorize(UUID orderId, Money amount);
}
