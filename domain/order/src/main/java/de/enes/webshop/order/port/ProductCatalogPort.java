package de.enes.webshop.order.port;

import de.enes.webshop.shared.Money;
import java.util.Collection;
import java.util.Map;

/**
 * Port to the product domain: looks up the current prices.
 *
 * <p>Implemented per variant: in the modulith in-process, in the microservices via HTTP.
 */
public interface ProductCatalogPort {

    /**
     * Returns the current prices of the products.
     *
     * @param productIds the products
     * @return the price per product id; products that do not exist are missing
     */
    Map<Long, Money> prices(Collection<Long> productIds);
}
