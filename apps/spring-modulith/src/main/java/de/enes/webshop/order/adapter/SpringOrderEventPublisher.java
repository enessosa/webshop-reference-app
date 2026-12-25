package de.enes.webshop.order.adapter;

import de.enes.webshop.order.model.OrderConfirmed;
import de.enes.webshop.order.port.OrderEventPublisher;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Modulith adapter for the order events: publishes them as Spring application events.
 * In the microservice variant, a Kafka adapter takes its place.
 *
 * <p>The event must be published inside a transaction: the Event Publication Registry stores it
 * in that transaction, and listeners ({@code @ApplicationModuleListener}) only run after the
 * commit. The order service opens the transaction (port {@code Transactions}), so that the
 * confirmed order and the event are committed together; {@code MANDATORY} makes a call without
 * one fail instead of losing the event silently.
 */
@Component
class SpringOrderEventPublisher implements OrderEventPublisher {

    private final ApplicationEventPublisher publisher;

    SpringOrderEventPublisher(final ApplicationEventPublisher publisher) {
        this.publisher = publisher;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void publish(final OrderConfirmed event) {
        publisher.publishEvent(event);
    }
}
