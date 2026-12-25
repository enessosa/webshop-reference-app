package de.enes.webshop.product.model;

import java.util.List;

/**
 * One page of products.
 *
 * @param items      the products of this page
 * @param page       the number of the page, starting at 0
 * @param size       the maximum number of products per page
 * @param totalItems the number of all matching products
 */
public record ProductPage(List<Product> items, int page, int size, long totalItems) {

    public ProductPage {
        items = List.copyOf(items);
    }
}
