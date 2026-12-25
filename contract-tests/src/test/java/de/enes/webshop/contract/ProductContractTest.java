package de.enes.webshop.contract;

import static de.enes.webshop.contract.Api.get;
import static org.assertj.core.api.Assertions.assertThat;

import de.enes.webshop.contract.Api.Response;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import tools.jackson.databind.JsonNode;

/**
 * Catalogue behaviour of the contract, against the seed data (10,000 products).
 */
@EnabledIfEnvironmentVariable(named = "BASE_URL", matches = ".+")
class ProductContractTest {

    private static final int PRODUCTS = 10_000;
    private static final int PAGE_SIZE = 20;

    @Test
    void health() {
        assertThat(get("/health").status()).isEqualTo(200);
    }

    @Test
    void listIsPagedAndOrderedById() {
        Response first = get("/products?page=0");
        Response second = get("/products?page=1");

        assertThat(first.status()).isEqualTo(200);
        assertThat(first.body().get("totalItems").asLong()).isEqualTo(PRODUCTS);
        assertThat(first.body().get("size").asInt()).isEqualTo(PAGE_SIZE);
        assertThat(ids(first)).hasSize(PAGE_SIZE).isSorted().startsWith(1L);
        assertThat(ids(second)).hasSize(PAGE_SIZE).startsWith(PAGE_SIZE + 1L);
    }

    @Test
    void pageWithoutDefaultStartsAtZero() {
        assertThat(ids(get("/products"))).isEqualTo(ids(get("/products?page=0")));
    }

    @Test
    void pageBehindTheLastIsEmpty() {
        Response response = get("/products?page=" + PRODUCTS);

        assertThat(response.status()).isEqualTo(200);
        assertThat(response.body().get("items")).isEmpty();
    }

    @Test
    void negativePageIsBadRequest() {
        assertProblem(get("/products?page=-1"), 400);
    }

    @Test
    void searchIgnoresCaseAndLooksAtNameAndDescription() {
        Response lower = get("/products/search?q=porcelain");
        Response upper = get("/products/search?q=PORCELAIN");

        assertThat(lower.status()).isEqualTo(200);
        assertThat(lower.body().get("totalItems").asLong()).isPositive()
                .isEqualTo(upper.body().get("totalItems").asLong());
        assertThat(lower.body().get("items")).allSatisfy(product ->
                assertThat((text(product, "name") + " " + text(product, "description")).toLowerCase())
                        .contains("porcelain"));
        assertThat(ids(lower)).isSorted();
    }

    @Test
    void searchWithoutQueryIsBadRequest() {
        assertProblem(get("/products/search"), 400);
        assertProblem(get("/products/search?q="), 400);
    }

    @Test
    void productDetail() {
        Response response = get("/products/1");

        assertThat(response.status()).isEqualTo(200);
        assertThat(response.body().get("id").asLong()).isEqualTo(1);
        assertThat(text(response.body().get("price"), "currency")).isEqualTo("EUR");
        assertThat(response.body().get("price").get("amount").decimalValue().scale()).isLessThanOrEqualTo(2);
    }

    @Test
    void unknownProductIsNotFound() {
        assertProblem(get("/products/" + (PRODUCTS + 1)), 404);
    }

    static void assertProblem(final Response response, final int status) {
        assertThat(response.status()).isEqualTo(status);
        assertThat(response.contentType()).startsWith("application/problem+json");
        assertThat(response.body().get("status").asInt()).isEqualTo(status);
    }

    private static List<Long> ids(final Response response) {
        List<Long> ids = new ArrayList<>();
        for (JsonNode product : response.body().get("items")) {
            ids.add(product.get("id").asLong());
        }
        return ids;
    }

    private static String text(final JsonNode node, final String field) {
        return node.get(field).asString();
    }
}
