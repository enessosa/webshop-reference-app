package de.enes.webshop.payment.adapter;

import de.enes.webshop.payment.port.PaymentProviderPort;
import de.enes.webshop.shared.Money;
import io.quarkus.runtime.Startup;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.time.Duration;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Simulated external payment provider: waits a fixed processing time ({@code PAYMENT_DELAY_MS})
 * and authorises every amount. Declines are decided by the domain rule, not here.
 *
 * <p>Fault injection for Study 03 ({@code FAULT_PAYMENT}): with {@link PaymentFault#CRASH} every
 * payment terminates the process at once, like a fatal error in the payment code. In the modular
 * monolith this takes down all domains of the deployable; with microservices only the payment
 * service. The platform (Docker {@code restart}, Kubernetes) restarts the process.
 */
@Startup
@Singleton
class SimulatedPaymentProvider implements PaymentProviderPort {

    private static final Logger LOG = Logger.getLogger(SimulatedPaymentProvider.class);
    /** Exit code of the injected crash, to tell it apart from other failures in the logs. */
    static final int CRASH_EXIT_CODE = 86;

    private final Duration delay;
    private final PaymentFault fault;
    private final Runnable crash;

    @Inject
    SimulatedPaymentProvider(@ConfigProperty(name = "webshop.payment.delay-ms") final long delayMs,
                             @ConfigProperty(name = "webshop.payment.fault") final PaymentFault fault) {
        // halt instead of exit: no shutdown hooks, no graceful shutdown – as with a real crash
        this(delayMs, fault, () -> Runtime.getRuntime().halt(CRASH_EXIT_CODE));
    }

    SimulatedPaymentProvider(final long delayMs, final PaymentFault fault, final Runnable crash) {
        this.delay = Duration.ofMillis(delayMs);
        this.fault = fault;
        this.crash = crash;
        if (fault != PaymentFault.OFF) {
            LOG.warnf("Fault injection active: FAULT_PAYMENT=%s", fault);
        }
    }

    @Override
    public boolean authorize(final UUID orderId, final Money amount) {
        if (fault == PaymentFault.CRASH) {
            LOG.errorf("FAULT_PAYMENT=crash: terminating the process while paying order %s", orderId);
            crash.run();
            throw new IllegalStateException("Injected payment crash");   // only reached in tests
        }
        if (!delay.isZero()) {
            try {
                Thread.sleep(delay);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return false;
            }
        }
        return true;
    }
}
