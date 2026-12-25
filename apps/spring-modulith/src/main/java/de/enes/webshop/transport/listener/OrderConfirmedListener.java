package de.enes.webshop.transport.listener;

import de.enes.webshop.order.model.OrderConfirmed;
import de.enes.webshop.transport.service.ShipmentService;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Creates the shipment when an order is confirmed. Runs asynchronously after the transaction that
 * published the event has committed, so it is not part of the checkout's response time.
 */
@Component
class OrderConfirmedListener {

    private final ShipmentService shipmentService;

    OrderConfirmedListener(final ShipmentService shipmentService) {
        this.shipmentService = shipmentService;
    }

    @ApplicationModuleListener
    void on(final OrderConfirmed event) {
        shipmentService.onOrderConfirmed(event);
    }
}
