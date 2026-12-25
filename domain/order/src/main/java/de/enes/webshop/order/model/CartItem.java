package de.enes.webshop.order.model;

/**
 * One position the customer checks out.
 *
 * @param productId the product to order
 * @param quantity  how many pieces, at least 1
 */
public record CartItem(long productId, int quantity) {
}
