/**
 * Transport domain: creates a shipment for every confirmed order. Runs asynchronously after the
 * checkout, triggered by the event {@link de.enes.webshop.order.model.OrderConfirmed} of the order
 * domain – a deliberate, allowed dependency (in the microservices it becomes the AsyncAPI contract).
 *
 * <p>Layers (sub-packages):
 * <ul>
 *   <li>{@code model}: business objects – may be used by other modules</li>
 *   <li>{@code service}: the use cases – may be called by other modules</li>
 *   <li>{@code port}: repositories – implemented only by this module's own adapters</li>
 * </ul>
 *
 * <p>Plain Java, no framework dependencies. Framework adapters live in further sub-packages of the
 * application variants.
 */
package de.enes.webshop.transport;
