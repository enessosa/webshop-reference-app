package de.enes.webshop.product.persistence;

import de.enes.webshop.product.model.Product;
import de.enes.webshop.shared.Money;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

/**
 * JPA mapping of a product (table {@code product}). Only used inside the persistence adapter.
 */
@Entity
@Table(name = "product")
class ProductEntity {

    @Id
    private long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String description;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    protected ProductEntity() {
        // for JPA
    }

    Product toDomain() {
        return new Product(id, name, description, Money.euros(price));
    }
}
