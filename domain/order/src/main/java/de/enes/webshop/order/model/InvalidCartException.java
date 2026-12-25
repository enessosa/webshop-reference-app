package de.enes.webshop.order.model;

/**
 * The checkout cannot be carried out, e.g. because the cart is empty, a quantity is not positive,
 * a product does not exist or the shipping address is incomplete.
 */
public class InvalidCartException extends RuntimeException {

    public InvalidCartException(final String message) {
        super(message);
    }
}
