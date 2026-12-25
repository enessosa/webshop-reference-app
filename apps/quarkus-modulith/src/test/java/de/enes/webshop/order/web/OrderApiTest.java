package de.enes.webshop.order.web;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;

import de.enes.webshop.TestData;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.ValidatableResponse;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.util.UUID;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests the checkout end to end: HTTP → order → product/payment modules → PostgreSQL, and the
 * asynchronous shipment via the event {@code OrderConfirmed} (same cases as the Spring variant).
 */
@QuarkusTest
class OrderApiTest {

    private static final String ADDRESS = """
            "shippingAddress": {"name": "Erika Mustermann", "street": "Lothstraße 64",
                                "postalCode": "80335", "city": "München", "country": "DE"}
            """;
    private static final String CHECKOUT = """
            {"items": [{"productId": 1, "quantity": 2}, {"productId": 2, "quantity": 1}], %s}
            """.formatted(ADDRESS);

    @Inject
    DataSource dataSource;

    @BeforeEach
    void loadTestData() {
        TestData.load(dataSource);
    }

    @Test
    void checkoutConfirmsOrderReducesStockAndCreatesShipment() {
        String id = checkout("c1", "key-1", CHECKOUT)
                .statusCode(201)
                .header("Location", containsString("/orders/"))
                .body("status", equalTo("CONFIRMED"))
                .body("cancellationReason", nullValue())
                .body("customerId", equalTo("c1"))
                .body("lines", hasSize(2))
                .body("lines[0].unitPrice.amount", equalTo(10.00f))
                .body("totalPrice.amount", equalTo(25.50f))
                .body("shippingAddress.city", equalTo("München"))
                .extract().path("id");
        UUID orderId = UUID.fromString(id);

        assertThat(available(1)).isEqualTo(98);
        assertThat(available(2)).isEqualTo(99);
        assertThat(count("select count(*) from payment where order_id = ? and status = 'AUTHORIZED'", orderId)).isOne();
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() ->
                assertThat(count("select count(*) from shipment where order_id = ?", orderId)).isOne());
        // Event Publication Registry: the publication is completed and therefore deleted
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() ->
                assertThat(count("select count(*) from event_publication where serialized_event like ?",
                        "%" + orderId + "%")).isZero());
    }

    @Test
    void notEnoughStockCancelsOrder() {
        checkout("c1", "key-1", """
                {"items": [{"productId": 1, "quantity": 1}, {"productId": 3, "quantity": 2}], %s}
                """.formatted(ADDRESS))
                .statusCode(201)
                .body("status", equalTo("CANCELLED"))
                .body("cancellationReason", equalTo("OUT_OF_STOCK"));

        assertThat(available(1)).isEqualTo(100);
        assertThat(available(3)).isEqualTo(1);
        assertThat(count("select count(*) from payment")).isZero();
    }

    @Test
    void declinedPaymentCancelsOrderAndReleasesStock() {
        String id = checkout("c1", "key-1", """
                {"items": [{"productId": 4, "quantity": 1}], %s}
                """.formatted(ADDRESS))
                .statusCode(201)
                .body("status", equalTo("CANCELLED"))
                .body("cancellationReason", equalTo("PAYMENT_DECLINED"))
                .extract().path("id");
        UUID orderId = UUID.fromString(id);

        assertThat(available(4)).isEqualTo(10);
        assertThat(count("select count(*) from reservation where order_id = ? and status = 'RELEASED'", orderId))
                .isOne();
        assertThat(count("select count(*) from shipment where order_id = ?", orderId)).isZero();
    }

    @Test
    void sameIdempotencyKeyReturnsSameOrderWithOnePayment() {
        String first = checkout("c1", "key-1", CHECKOUT).extract().path("id");
        String second = checkout("c1", "key-1", CHECKOUT).statusCode(201).extract().path("id");

        assertThat(second).isEqualTo(first);
        assertThat(count("select count(*) from orders")).isOne();
        assertThat(count("select count(*) from payment")).isOne();
        assertThat(available(1)).isEqualTo(98);
    }

    @Test
    void sameIdempotencyKeyWithDifferentContentIsUnprocessable() {
        checkout("c1", "key-1", CHECKOUT);

        checkout("c1", "key-1", """
                {"items": [{"productId": 1, "quantity": 5}], %s}
                """.formatted(ADDRESS))
                .statusCode(422)
                .body("status", equalTo(422));
    }

    @Test
    void customerCanOnlyReadOwnOrders() {
        String id = checkout("c1", "key-1", CHECKOUT).extract().path("id");

        given().header("X-Customer-Id", "c1").get("/orders/{id}", id).then()
                .statusCode(200)
                .body("id", equalTo(id))
                .body("status", equalTo("CONFIRMED"));
        given().header("X-Customer-Id", "c2").get("/orders/{id}", id).then()
                .statusCode(404);
    }

    @Test
    void invalidCheckoutIsBadRequest() {
        checkout("c1", "key-1", "{\"items\": [], %s}".formatted(ADDRESS))
                .statusCode(400)
                .body("detail", equalTo("The cart is empty"));
        checkout("c1", "key-2", "{\"items\": [{\"productId\": 999, \"quantity\": 1}], %s}".formatted(ADDRESS))
                .statusCode(400)
                .body("detail", equalTo("Product 999 does not exist"));
        checkout("c1", "key-3", "{\"items\": [{\"productId\": 1, \"quantity\": 1}]}")
                .statusCode(400)
                .body("detail", equalTo("The shipping address is incomplete"));
        checkout("c1", "key-4", "{\"items\": \"x\"}")
                .statusCode(400)
                .body("detail", equalTo("Failed to read request"));
        assertThat(count("select count(*) from orders")).isZero();
    }

    @Test
    void missingHeadersAreBadRequest() {
        given().header("Idempotency-Key", "key-1").contentType("application/json").body(CHECKOUT)
                .post("/orders").then()
                .statusCode(400)
                .body("detail", equalTo("Header X-Customer-Id is missing"));
        given().header("X-Customer-Id", "c1").contentType("application/json").body(CHECKOUT)
                .post("/orders").then()
                .statusCode(400);
    }

    @Test
    void unknownOrMalformedOrderId() {
        given().header("X-Customer-Id", "c1").get("/orders/{id}", "00000000-0000-0000-0000-000000000000").then()
                .statusCode(404)
                .body("detail", equalTo("Order not found"));
        given().header("X-Customer-Id", "c1").get("/orders/{id}", "abc").then()
                .statusCode(400);
    }

    @Test
    void healthIsAvailableAtContractPath() {
        given().get("/health").then().statusCode(200);
    }

    private static ValidatableResponse checkout(final String customer, final String key, final String json) {
        return given().header("X-Customer-Id", customer).header("Idempotency-Key", key)
                .contentType("application/json").body(json)
                .post("/orders").then();
    }

    private int available(final long productId) {
        return count("select available from stock where product_id = ?", productId);
    }

    private int count(final String sql, final Object... args) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) {
                statement.setObject(i + 1, args[i]);
            }
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getInt(1);
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }
}
