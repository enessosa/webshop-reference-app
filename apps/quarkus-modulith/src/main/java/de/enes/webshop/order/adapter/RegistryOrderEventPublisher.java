package de.enes.webshop.order.adapter;

import de.enes.webshop.events.EventPublicationRegistry;
import de.enes.webshop.order.model.OrderConfirmed;
import de.enes.webshop.order.port.OrderEventPublisher;
import jakarta.inject.Singleton;
import jakarta.transaction.Transactional;

/**
 * Modulith adapter for the order events: stores them in the Event Publication Registry, which
 * delivers them to the listeners of other modules after the commit.
 * In the microservice variant, a Kafka adapter takes its place.
 *
 * <p>The event must be published inside a transaction (opened by the order service via the port
 * {@code Transactions}), so that the confirmed order and the event are committed together;
 * {@code MANDATORY} makes a call without one fail instead of losing the event silently.
 */
@Singleton
class RegistryOrderEventPublisher implements OrderEventPublisher {

    private final EventPublicationRegistry registry;

    RegistryOrderEventPublisher(final EventPublicationRegistry registry) {
        this.registry = registry;
    }

    @Override
    @Transactional(Transactional.TxType.MANDATORY)
    public void publish(final OrderConfirmed event) {
        registry.publish(event);
    }
}
