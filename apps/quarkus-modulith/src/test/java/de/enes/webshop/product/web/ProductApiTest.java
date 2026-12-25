package de.enes.webshop.product.web;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;

import de.enes.webshop.TestData;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests the product API end to end: HTTP → product service → PostgreSQL (same cases as the Spring variant).
 */
@QuarkusTest
class ProductApiTest {

    @Inject
    DataSource dataSource;

    @BeforeEach
    void loadTestData() {
        TestData.load(dataSource);
    }

    @Test
    void listsProductsPageByPage() {
        given().get("/products").then()
                .statusCode(200)
                .body("items", hasSize(4))
                .body("items[0].id", equalTo(1))
                .body("items[0].price.amount", equalTo(10.00f))
                .body("items[0].price.currency", equalTo("EUR"))
                .body("page", equalTo(0))
                .body("totalItems", equalTo(4));
        given().queryParam("page", 1).get("/products").then()
                .statusCode(200)
                .body("items", hasSize(0));
    }

    @Test
    void searchesNameAndDescription() {
        given().queryParam("q", "PORCELAIN").get("/products/search").then()
                .statusCode(200)
                .body("items.id", contains(1, 3));
    }

    @Test
    void returnsProductDetail() {
        given().get("/products/{id}", 2).then()
                .statusCode(200)
                .body("name", equalTo("Tea pot"))
                .body("price.amount", equalTo(5.50f));
    }

    @Test
    void unknownProductIsNotFound() {
        given().get("/products/{id}", 999).then()
                .statusCode(404)
                .contentType(startsWith("application/problem+json"))
                .body("detail", equalTo("Product not found"));
    }

    @Test
    void invalidInputIsBadRequest() {
        given().queryParam("page", -1).get("/products").then().statusCode(400);
        given().queryParam("page", "abc").get("/products").then().statusCode(400);
        given().queryParam("q", " ").get("/products/search").then().statusCode(400);
        given().queryParam("q", "").get("/products/search").then().statusCode(400)
                .body("detail", equalTo("Search query must not be blank"));
        given().get("/products/search").then().statusCode(400);
        given().get("/products/abc").then().statusCode(400);
    }
}
