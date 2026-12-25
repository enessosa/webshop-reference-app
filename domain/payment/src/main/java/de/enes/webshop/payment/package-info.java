/**
 * Payment domain: carries out the payment of an order. The external payment provider is a port
 * ({@link de.enes.webshop.payment.port.PaymentProviderPort}); its simulation lives in the adapter.
 *
 * <p>Layers (sub-packages):
 * <ul>
 *   <li>{@code model}: business objects, events and business exceptions – may be used by other modules</li>
 *   <li>{@code service}: the use cases – may be called by other modules</li>
 *   <li>{@code port}: repositories and outgoing ports – implemented only by this module's own adapters</li>
 * </ul>
 *
 * <p>Plain Java, no framework dependencies. Framework adapters live in further sub-packages of the
 * application variants (e.g. {@code web}, {@code persistence}, {@code adapter}).
 */
package de.enes.webshop.payment;
