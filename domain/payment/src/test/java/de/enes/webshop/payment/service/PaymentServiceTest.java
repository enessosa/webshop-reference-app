package de.enes.webshop.payment.service;

import static org.assertj.core.api.Assertions.assertThat;
import de.enes.webshop.payment.model.Payment;
import de.enes.webshop.payment.model.PaymentStatus;
import de.enes.webshop.payment.port.PaymentProviderPort;
import de.enes.webshop.payment.port.PaymentRepository;
import de.enes.webshop.shared.Money;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class PaymentServiceTest {

    private static final UUID ORDER = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final Instant NOW = Instant.parse("2026-12-06T10:00:00Z");

    private final InMemoryPayments payments = new InMemoryPayments();
    private final CountingProvider provider = new CountingProvider();
    private final AtomicInteger nextId = new AtomicInteger();
    private final PaymentService service = new PaymentService(payments, provider,
            Clock.fixed(NOW, ZoneOffset.UTC), () -> new UUID(0, nextId.incrementAndGet()));

    @Test
    void authorisesAmountUpToTheLimit() {
        Payment payment = service.pay(ORDER, Money.euros("5000.00"));

        assertThat(payment.status()).isEqualTo(PaymentStatus.AUTHORIZED);
        assertThat(payment.orderId()).isEqualTo(ORDER);
        assertThat(payment.createdAt()).isEqualTo(NOW);
        assertThat(provider.calls).isEqualTo(1);
        assertThat(payments.findByOrderId(ORDER)).contains(payment);
    }

    @Test
    void declinesAmountAboveTheLimitWithoutAskingTheProvider() {
        Payment payment = service.pay(ORDER, Money.euros("5000.01"));

        assertThat(payment.status()).isEqualTo(PaymentStatus.DECLINED);
        assertThat(provider.calls).isZero();
        assertThat(payments.findByOrderId(ORDER)).contains(payment);
    }

    @Test
    void declinesIfTheProviderRefuses() {
        provider.authorize = false;

        assertThat(service.pay(ORDER, Money.euros("10.00")).status()).isEqualTo(PaymentStatus.DECLINED);
    }

    @Test
    void payingTwiceReturnsTheExistingPaymentWithoutChargingAgain() {
        Payment first = service.pay(ORDER, Money.euros("10.00"));
        Payment second = service.pay(ORDER, Money.euros("10.00"));

        assertThat(second).isEqualTo(first);
        assertThat(provider.calls).isEqualTo(1);
        assertThat(payments.saved).isEqualTo(1);
    }

    private static final class CountingProvider implements PaymentProviderPort {
        private int calls;
        private boolean authorize = true;

        @Override
        public boolean authorize(final UUID orderId, final Money amount) {
            calls++;
            return authorize;
        }
    }

    private static final class InMemoryPayments implements PaymentRepository {
        private final Map<UUID, Payment> byOrder = new HashMap<>();
        private int saved;

        @Override
        public Optional<Payment> findByOrderId(final UUID orderId) {
            return Optional.ofNullable(byOrder.get(orderId));
        }

        @Override
        public void save(final Payment payment) {
            saved++;
            byOrder.put(payment.orderId(), payment);
        }
    }
}
