package de.enes.webshop.product.model;

/**
 * The available quantity of a product. It is never negative.
 *
 * @param productId the product
 * @param available the quantity that can still be reserved
 */
public record Stock(long productId, int available) {

    public Stock {
        if (available < 0) {
            throw new IllegalArgumentException("Stock of product " + productId + " must not be negative");
        }
    }

    /**
     * Checks whether the quantity can be reserved.
     *
     * @param quantity the quantity to reserve
     * @return true if enough is available
     */
    public boolean covers(final int quantity) {
        return available >= quantity;
    }

    /**
     * Takes the quantity out of the stock.
     *
     * @param quantity the quantity to reserve
     * @return the reduced stock
     * @throws IllegalArgumentException if not enough is available
     */
    public Stock reserve(final int quantity) {
        return new Stock(productId, available - quantity);
    }

    /**
     * Puts the quantity back into the stock.
     *
     * @param quantity the quantity that was reserved
     * @return the increased stock
     */
    public Stock release(final int quantity) {
        return new Stock(productId, available + quantity);
    }
}
