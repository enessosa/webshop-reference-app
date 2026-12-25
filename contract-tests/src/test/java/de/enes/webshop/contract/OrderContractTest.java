package de.enes.webshop.contract;

import static de.enes.webshop.contract.Api.checkout;
import static de.enes.webshop.contract.Api.get;
import static de.enes.webshop.contract.Api.newCustomer;
import static de.enes.webshop.contract.Api.newKey;
import static de.enes.webshop.contract.Api.post;
import static de.enes.webshop.contract.ProductContractTest.assertProblem;
import static org.assertj.core.api.Assertions.assertThat;

import de.enes.webshop.contract.Api.Response;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import tools.jackson.databind.JsonNode;

/**
 * Checkout behaviour of the contract: confirmation, idempotency, both cancellation reasons and
 * the visibility of orders. Every test uses a new customer, so the suite can be repeated.
 */
@EnabledIfEnvironmentVariable(named = "BASE_URL", matches = ".+")
class OrderContractTest {

    private static final BigDecimal PAYMENT_LIMIT = new BigDecimal("5000.00");
    /** More than the stock of any seeded product. */
    private static final long TOO_MANY = 1_000_000;

    @Test
    void checkoutConfirmsOrderWithCurrentPrices() {
        BigDecimal price1 = price(1);
        BigDecimal price2 = price(2);
        String customer = newCustomer();

        Response response = checkout(customer, newKey(), 1, 2, 2, 1);

        assertThat(response.status()).isEqualTo(201);
        JsonNode order = response.body();
        assertThat(response.location()).endsWith("/orders/" + order.get("id").asString());
        assertThat(order.get("status").asString()).isEqualTo("CONFIRMED");
        assertThat(order.path("cancellationReason").isNull() || order.path("cancellationReason").isMissingNode())
                .isTrue();
        assertThat(order.get("customerId").asString()).isEqualTo(customer);
        assertThat(order.get("lines")).hasSize(2);
        assertThat(amount(order.get("lines").get(0).get("unitPrice"))).isEqualByComparingTo(price1);
        assertThat(amount(order.get("totalPrice")))
                .isEqualByComparingTo(price1.multiply(BigDecimal.TWO).add(price2));
        assertThat(order.get("shippingAddress").get("city").asString()).isEqualTo("München");
    }

    @Test
    void sameKeyReturnsSameOrder() {
        String customer = newCustomer();
        String key = newKey();

        Response first = checkout(customer, key, 3, 1);
        Response second = checkout(customer, key, 3, 1);

        assertThat(second.status()).isEqualTo(201);
        assertThat(second.body().get("id")).isEqualTo(first.body().get("id"));
    }

    @Test
    void sameKeyIsScopedToTheCustomer() {
        String key = newKey();

        Response first = checkout(newCustomer(), key, 3, 1);
        Response second = checkout(newCustomer(), key, 3, 1);

        assertThat(second.status()).isEqualTo(201);
        assertThat(second.body().get("id")).isNotEqualTo(first.body().get("id"));
    }

    @Test
    void sameKeyWithOtherContentIsUnprocessable() {
        String customer = newCustomer();
        String key = newKey();
        checkout(customer, key, 3, 1);

        assertProblem(checkout(customer, key, 3, 2), 422);
    }

    @Test
    void notEnoughStockCancelsOrder() {
        Response response = checkout(newCustomer(), newKey(), 4, TOO_MANY);

        assertThat(response.status()).isEqualTo(201);
        assertThat(response.body().get("status").asString()).isEqualTo("CANCELLED");
        assertThat(response.body().get("cancellationReason").asString()).isEqualTo("OUT_OF_STOCK");
    }

    @Test
    void amountAboveLimitIsDeclined() {
        // the most expensive product of the first page keeps the quantity (and the stock needed) small
        JsonNode product = mostExpensiveOnFirstPage();
        long quantity = PAYMENT_LIMIT.divide(amount(product.get("price")), 0, RoundingMode.FLOOR).longValue() + 1;

        Response response = checkout(newCustomer(), newKey(), product.get("id").asLong(), quantity);

        assertThat(response.status()).isEqualTo(201);
        assertThat(amount(response.body().get("totalPrice"))).isGreaterThan(PAYMENT_LIMIT);
        assertThat(response.body().get("status").asString()).isEqualTo("CANCELLED");
        assertThat(response.body().get("cancellationReason").asString()).isEqualTo("PAYMENT_DECLINED");
    }

    @Test
    void customerReadsOnlyOwnOrders() {
        String customer = newCustomer();
        String id = checkout(customer, newKey(), 5, 1).body().get("id").asString();

        Response own = get("/orders/" + id, "X-Customer-Id", customer);
        assertThat(own.status()).isEqualTo(200);
        assertThat(own.body().get("id").asString()).isEqualTo(id);

        assertProblem(get("/orders/" + id, "X-Customer-Id", newCustomer()), 404);
    }

    @Test
    void unknownAndMalformedOrderIds() {
        assertProblem(get("/orders/00000000-0000-0000-0000-000000000000", "X-Customer-Id", newCustomer()), 404);
        assertProblem(get("/orders/not-a-uuid", "X-Customer-Id", newCustomer()), 400);
    }

    @Test
    void invalidCheckoutsAreBadRequests() {
        String customer = newCustomer();
        assertProblem(post("/orders", Map.of("items", List.of(), "shippingAddress", Api.ADDRESS),
                "X-Customer-Id", customer, "Idempotency-Key", newKey()), 400);
        assertProblem(checkout(customer, newKey(), 1, 0), 400);
        assertProblem(checkout(customer, newKey(), 10_001, 1), 400);   // unknown product
        assertProblem(post("/orders", Map.of("items", List.of(Map.of("productId", 1, "quantity", 1))),
                "X-Customer-Id", customer, "Idempotency-Key", newKey()), 400);   // no address
    }

    @Test
    void missingHeadersAreBadRequests() {
        Map<String, Object> body = Map.of("items", List.of(Map.of("productId", 1, "quantity", 1)),
                "shippingAddress", Api.ADDRESS);
        assertProblem(post("/orders", body, "Idempotency-Key", newKey()), 400);
        assertProblem(post("/orders", body, "X-Customer-Id", newCustomer()), 400);
        assertProblem(get("/orders/00000000-0000-0000-0000-000000000000"), 400);
    }

    private static BigDecimal price(final long productId) {
        return amount(get("/products/" + productId).body().get("price"));
    }

    private static JsonNode mostExpensiveOnFirstPage() {
        JsonNode best = null;
        for (JsonNode product : get("/products?page=0").body().get("items")) {
            if (best == null || amount(product.get("price")).compareTo(amount(best.get("price"))) > 0) {
                best = product;
            }
        }
        return best;
    }

    private static BigDecimal amount(final JsonNode money) {
        return money.get("amount").decimalValue();
    }
}
