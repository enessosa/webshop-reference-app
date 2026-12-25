package de.enes.webshop.product.port;

import de.enes.webshop.product.model.Stock;
import java.util.Collection;
import java.util.List;

/**
 * Port for the stock of the products. Implemented by the persistence adapter of each variant.
 */
public interface StockRepository {

    /**
     * Loads the stock of the given products and locks it until the end of the current transaction,
     * so that two concurrent reservations cannot both take the last pieces. Unknown ids are skipped.
     *
     * @param productIds the products
     * @return their stock, in any order
     */
    List<Stock> lockAll(Collection<Long> productIds);

    /**
     * Stores the changed stock.
     *
     * @param stock the stock to store
     */
    void saveAll(Collection<Stock> stock);
}
