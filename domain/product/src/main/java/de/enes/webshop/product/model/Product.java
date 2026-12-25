package de.enes.webshop.product.model;

import de.enes.webshop.shared.Money;
import java.util.Objects;

/**
 * A product of the catalogue.
 *
 * @param id          the id of the product
 * @param name        the name, not blank
 * @param description the description, may be empty
 * @param price       the current price
 */
public record Product(long id, String name, String description, Money price) {

    public Product {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Product name must not be blank");
        }
        description = Objects.requireNonNullElse(description, "");
        Objects.requireNonNull(price, "price");
    }
}
