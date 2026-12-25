package de.enes.webshop.order.model;

/**
 * The idempotency key was already used for a checkout with different content.
 */
public class IdempotencyKeyConflictException extends RuntimeException {

    public IdempotencyKeyConflictException(final String idempotencyKey) {
        super("Idempotency key " + idempotencyKey + " was already used for a different checkout");
    }
}
