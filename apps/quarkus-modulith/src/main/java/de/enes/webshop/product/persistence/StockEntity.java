package de.enes.webshop.product.persistence;

import de.enes.webshop.product.model.Stock;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * JPA mapping of the stock of a product (table {@code stock}).
 */
@Entity
@Table(name = "stock")
class StockEntity {

    @Id
    @Column(name = "product_id")
    private long productId;

    @Column(nullable = false)
    private int available;

    protected StockEntity() {
        // for JPA
    }

    void update(final Stock stock) {
        this.available = stock.available();
    }

    Stock toDomain() {
        return new Stock(productId, available);
    }
}
