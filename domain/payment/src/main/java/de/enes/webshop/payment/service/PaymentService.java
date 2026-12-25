package de.enes.webshop.payment.service;

import de.enes.webshop.payment.model.Payment;
import de.enes.webshop.payment.model.PaymentStatus;
import de.enes.webshop.payment.port.PaymentProviderPort;
import de.enes.webshop.payment.port.PaymentRepository;
import de.enes.webshop.shared.Money;
import java.time.Clock;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Business logic of the payment domain. Identical in all variants; only the adapters behind the ports change.
 */
public class PaymentService {

    /**
     * Amounts above this limit are always declined. This makes the error case deterministic:
     * tests and load scenarios trigger it with a large order instead of chance.
     */
    public static final Money LIMIT = Money.euros("5000.00");

    private final PaymentRepository payments;
    private final PaymentProviderPort provider;
    private final Clock clock;
    private final Supplier<UUID> ids;

    public PaymentService(final PaymentRepository payments, final PaymentProviderPort provider,
                          final Clock clock, final Supplier<UUID> ids) {
        this.payments = payments;
        this.provider = provider;
        this.clock = clock;
        this.ids = ids;
    }

    /**
     * Pays the amount for the order.
     *
     * <p>Idempotent per order: if the order was already paid, the existing payment is returned
     * and nothing is charged again.
     *
     * @param orderId the order to pay for
     * @param amount  the amount
     * @return the payment, authorised or declined
     */
    public Payment pay(final UUID orderId, final Money amount) {
        Optional<Payment> existing = payments.findByOrderId(orderId);
        if (existing.isPresent()) {
            return existing.get();
        }
        boolean authorized = !amount.isGreaterThan(LIMIT) && provider.authorize(orderId, amount);
        Payment payment = new Payment(ids.get(), orderId, amount,
                authorized ? PaymentStatus.AUTHORIZED : PaymentStatus.DECLINED, clock.instant());
        payments.save(payment);
        return payment;
    }

    /**
     * Finds the payment of an order.
     *
     * @param orderId the order
     * @return the payment, or empty if the order was not paid yet
     */
    public Optional<Payment> findPayment(final UUID orderId) {
        return payments.findByOrderId(orderId);
    }
}
