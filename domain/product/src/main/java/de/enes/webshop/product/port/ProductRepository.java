package de.enes.webshop.product.port;

import de.enes.webshop.product.model.Product;
import de.enes.webshop.product.model.ProductPage;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Port for reading products. Implemented by the persistence adapter of each variant.
 */
public interface ProductRepository {

    /**
     * Finds a product by its id.
     *
     * @param id the id of the product
     * @return the product, or empty if there is none
     */
    Optional<Product> findById(long id);

    /**
     * Finds the products with the given ids. Unknown ids are skipped.
     *
     * @param ids the ids of the products
     * @return the products found, in any order
     */
    List<Product> findAllById(Collection<Long> ids);

    /**
     * Returns one page of all products, ordered by id.
     *
     * @param page the number of the page, starting at 0
     * @param size the number of products per page
     * @return the page
     */
    ProductPage findPage(int page, int size);

    /**
     * Returns one page of the products whose name or description contains the query (case-insensitive),
     * ordered by id.
     *
     * @param query the text to search for, not blank
     * @param page  the number of the page, starting at 0
     * @param size  the number of products per page
     * @return the page
     */
    ProductPage search(String query, int page, int size);
}
