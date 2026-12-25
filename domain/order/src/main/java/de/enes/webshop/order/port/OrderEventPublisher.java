package de.enes.webshop.order.port;

import de.enes.webshop.order.model.OrderConfirmed;

/**
 * Port for publishing the events of the order domain.
 *
 * <p>Implemented per variant: in the modulith as application event, in the microservices via Kafka.
 */
public interface OrderEventPublisher {

    /**
     * Publishes that an order was confirmed.
     *
     * @param event the event
     */
    void publish(OrderConfirmed event);
}
