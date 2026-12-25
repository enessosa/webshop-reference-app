package de.enes.webshop.order.model;

import de.enes.webshop.shared.Money;
import java.util.Objects;

/**
 * One position of an order, with the unit price at the time of the order (snapshot).
 *
 * @param productId the ordered product
 * @param quantity  how many pieces, at least 1
 * @param unitPrice the price of one piece when the order was placed
 */
public record OrderLine(long productId, int quantity, Money unitPrice) {

    public OrderLine {
        if (quantity < 1) {
            throw new IllegalArgumentException("Quantity of product " + productId + " must be at least 1");
        }
        Objects.requireNonNull(unitPrice, "unitPrice");
    }

    /**
     * Returns the price of this line.
     *
     * @return quantity × unit price
     */
    public Money lineTotal() {
        return unitPrice.times(quantity);
    }
}
