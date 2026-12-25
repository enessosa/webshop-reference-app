package de.enes.webshop.order.port;

/**
 * Port for running several steps atomically, without a framework in the domain.
 *
 * <p>The checkout uses it so that the confirmed order and its {@code OrderConfirmed} event are
 * stored together: either both or neither (the event store is the Event Publication Registry in
 * the modulith, an outbox table in the microservices).
 */
public interface Transactions {

    /**
     * Runs the work in one transaction; if it throws, nothing of it is stored.
     *
     * @param work the steps to run atomically
     */
    void inTransaction(Runnable work);
}
