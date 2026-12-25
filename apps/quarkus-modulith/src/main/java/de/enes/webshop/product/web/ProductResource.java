package de.enes.webshop.product.web;

import de.enes.webshop.Problem;
import de.enes.webshop.product.model.Product;
import de.enes.webshop.product.model.ProductPage;
import de.enes.webshop.product.service.ProductService;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

/**
 * REST adapter for the product resource, see {@code api/openapi.yaml}.
 * Uses the domain types directly as response bodies.
 *
 * <p>Parameters are read as strings and converted here: JAX-RS would answer a non-numeric id or
 * page with 404, the contract requires 400.
 */
@Path("/products")
@Produces(MediaType.APPLICATION_JSON)
class ProductResource {

    private final ProductService productService;

    ProductResource(final ProductService productService) {
        this.productService = productService;
    }

    @GET
    public ProductPage listProducts(@QueryParam("page") final String page) {
        return productService.listProducts(page(page));
    }

    @GET
    @Path("/search")
    public ProductPage searchProducts(@Context final UriInfo uri, @QueryParam("page") final String page) {
        // read from the query string: @QueryParam gives null for an empty value ("?q="), which the
        // domain must see as a blank query, not as a missing parameter
        String q = uri.getQueryParameters().getFirst("q");
        if (q == null) {
            throw new BadRequestException("Required parameter 'q' is not present.");
        }
        return productService.searchProducts(q, page(page));
    }

    @GET
    @Path("/{id}")
    public Product getProduct(@PathParam("id") final String id) {
        return productService.findProduct(number(id, "id"))
                .orElseThrow(() -> new NotFoundException("Product not found"));
    }

    /** The domain rejects invalid input (negative page, blank query) with IllegalArgumentException. */
    @ServerExceptionMapper
    public Response invalidInput(final IllegalArgumentException e) {
        return Problem.response(Response.Status.BAD_REQUEST.getStatusCode(), e.getMessage());
    }

    private static int page(final String page) {
        if (page == null) {
            return 0;
        }
        try {
            return Integer.parseInt(page);
        } catch (NumberFormatException e) {
            throw new BadRequestException("Failed to convert 'page' with value: '" + page + "'");
        }
    }

    private static long number(final String value, final String name) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            throw new BadRequestException("Failed to convert '" + name + "' with value: '" + value + "'");
        }
    }
}
