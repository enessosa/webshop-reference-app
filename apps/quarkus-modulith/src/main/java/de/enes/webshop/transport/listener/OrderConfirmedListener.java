package de.enes.webshop.transport.listener;

import de.enes.webshop.events.ModuleListener;
import de.enes.webshop.order.model.OrderConfirmed;
import de.enes.webshop.transport.service.ShipmentService;
import jakarta.inject.Singleton;

/**
 * Creates the shipment when an order is confirmed. Runs asynchronously after the transaction that
 * published the event has committed, so it is not part of the checkout's response time.
 */
@Singleton
class OrderConfirmedListener implements ModuleListener<OrderConfirmed> {

    /** Same id as Spring Modulith gives the listener in the Spring variant. */
    static final String ID = OrderConfirmedListener.class.getName() + ".on(" + OrderConfirmed.class.getName() + ")";

    private final ShipmentService shipmentService;

    OrderConfirmedListener(final ShipmentService shipmentService) {
        this.shipmentService = shipmentService;
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public Class<OrderConfirmed> eventType() {
        return OrderConfirmed.class;
    }

    @Override
    public void on(final OrderConfirmed event) {
        shipmentService.onOrderConfirmed(event);
    }
}
