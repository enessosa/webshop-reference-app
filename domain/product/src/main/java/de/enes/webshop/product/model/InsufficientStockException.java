package de.enes.webshop.product.model;

import java.util.List;

/**
 * At least one product does not exist or has not enough stock. Nothing was reserved.
 */
public class InsufficientStockException extends RuntimeException {

    private final List<Long> productIds;

    public InsufficientStockException(final List<Long> productIds) {
        super("Not enough stock for products " + productIds);
        this.productIds = List.copyOf(productIds);
    }

    /**
     * Returns the products that could not be reserved.
     *
     * @return their ids
     */
    public List<Long> productIds() {
        return productIds;
    }
}
