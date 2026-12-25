package de.enes.webshop.product.web;

import de.enes.webshop.product.model.Product;
import de.enes.webshop.product.model.ProductPage;
import de.enes.webshop.product.service.ProductService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * REST adapter for the product resource, see {@code api/openapi.yaml}.
 * Uses the domain types directly as response bodies.
 */
@RestController
@RequestMapping("/products")
class ProductController {

    private final ProductService productService;

    ProductController(final ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    ProductPage listProducts(@RequestParam(defaultValue = "0") final int page) {
        return productService.listProducts(page);
    }

    @GetMapping("/search")
    ProductPage searchProducts(@RequestParam final String q, @RequestParam(defaultValue = "0") final int page) {
        return productService.searchProducts(q, page);
    }

    @GetMapping("/{id}")
    Product getProduct(@PathVariable final long id) {
        return productService.findProduct(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
    }
}
