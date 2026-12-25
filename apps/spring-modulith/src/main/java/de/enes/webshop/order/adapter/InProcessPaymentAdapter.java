package de.enes.webshop.order.adapter;

import de.enes.webshop.order.port.PaymentPort;
import de.enes.webshop.payment.service.PaymentService;
import de.enes.webshop.shared.Money;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Modulith adapter for the port to the payment domain: calls the payment module in-process.
 * In the microservice variant, an HTTP adapter takes its place.
 */
@Component
class InProcessPaymentAdapter implements PaymentPort {

    private final PaymentService payments;

    InProcessPaymentAdapter(final PaymentService payments) {
        this.payments = payments;
    }

    @Override
    public boolean pay(final UUID orderId, final Money amount) {
        return payments.pay(orderId, amount).isAuthorized();
    }
}
