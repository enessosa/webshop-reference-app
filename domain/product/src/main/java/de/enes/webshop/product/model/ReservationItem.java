package de.enes.webshop.product.model;

/**
 * One position of a stock reservation.
 *
 * @param productId the reserved product
 * @param quantity  the reserved quantity, at least 1
 */
public record ReservationItem(long productId, int quantity) {

    public ReservationItem {
        if (quantity < 1) {
            throw new IllegalArgumentException("Quantity of product " + productId + " must be at least 1");
        }
    }
}
