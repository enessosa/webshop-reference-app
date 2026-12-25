package de.enes.webshop.payment.adapter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import de.enes.webshop.shared.Money;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class SimulatedPaymentProviderTest {

    private final AtomicInteger crashes = new AtomicInteger();

    @Test
    void authorisesWithoutFault() {
        SimulatedPaymentProvider provider = new SimulatedPaymentProvider(0, PaymentFault.OFF, crashes::incrementAndGet);

        assertThat(provider.authorize(UUID.randomUUID(), Money.euros("10.00"))).isTrue();
        assertThat(crashes).hasValue(0);
    }

    @Test
    void crashFaultTerminatesTheProcessOnEveryPayment() {
        SimulatedPaymentProvider provider =
                new SimulatedPaymentProvider(0, PaymentFault.CRASH, crashes::incrementAndGet);

        assertThatIllegalStateException().isThrownBy(() -> provider.authorize(UUID.randomUUID(), Money.euros("1.00")));
        assertThatIllegalStateException().isThrownBy(() -> provider.authorize(UUID.randomUUID(), Money.euros("1.00")));
        assertThat(crashes).hasValue(2);
    }
}
