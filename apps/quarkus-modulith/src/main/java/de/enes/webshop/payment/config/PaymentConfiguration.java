package de.enes.webshop.payment.config;

import de.enes.webshop.payment.port.PaymentProviderPort;
import de.enes.webshop.payment.port.PaymentRepository;
import de.enes.webshop.payment.service.PaymentService;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;
import java.time.Clock;
import java.util.UUID;

/**
 * Wires the framework-free payment service with the Quarkus adapters behind its ports.
 *
 * <p>No transaction around {@code pay}: the simulated provider waits {@code PAYMENT_DELAY_MS}, and a
 * transaction would hold a database connection during that time. Idempotency is secured by the
 * unique constraint on {@code payment.order_id}.
 */
@Singleton
class PaymentConfiguration {

    @Produces
    @Singleton
    PaymentService paymentService(final PaymentRepository payments, final PaymentProviderPort provider) {
        return new PaymentService(payments, provider, Clock.systemUTC(), UUID::randomUUID);
    }
}
