package de.enes.webshop.order.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * What the customer checks out: the positions of the cart and the shipping address.
 * It is the body of {@code POST /orders}.
 *
 * @param items           the positions, each product at most once
 * @param shippingAddress where the order is shipped to
 */
public record Checkout(List<CartItem> items, ShippingAddress shippingAddress) {

    public Checkout {
        // no List.copyOf: it rejects null elements, which the order service reports as invalid cart instead
        items = items == null ? List.of() : Collections.unmodifiableList(new ArrayList<>(items));
    }
}
