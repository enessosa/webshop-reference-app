package de.enes.webshop.order.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import de.enes.webshop.TestcontainersConfiguration;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Tests the checkout end to end: HTTP → order → product/payment modules → PostgreSQL,
 * and the asynchronous shipment via the event {@code OrderConfirmed}.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Sql("/test-data.sql")
class OrderApiIntegrationTest {

    private static final String ADDRESS = """
            "shippingAddress": {"name": "Erika Mustermann", "street": "Lothstraße 64",
                                "postalCode": "80335", "city": "München", "country": "DE"}
            """;
    private static final String CHECKOUT = """
            {"items": [{"productId": 1, "quantity": 2}, {"productId": 2, "quantity": 1}], %s}
            """.formatted(ADDRESS);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void checkoutConfirmsOrderReducesStockAndCreatesShipment() throws Exception {
        String body = checkout("c1", "key-1", CHECKOUT)
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/orders/")))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.cancellationReason").doesNotExist())
                .andExpect(jsonPath("$.customerId").value("c1"))
                .andExpect(jsonPath("$.lines.length()").value(2))
                .andExpect(jsonPath("$.lines[0].unitPrice.amount").value(10.00))
                .andExpect(jsonPath("$.totalPrice.amount").value(25.50))
                .andExpect(jsonPath("$.shippingAddress.city").value("München"))
                .andReturn().getResponse().getContentAsString();
        UUID id = UUID.fromString(JsonPath.read(body, "$.id"));

        assertThat(available(1)).isEqualTo(98);
        assertThat(available(2)).isEqualTo(99);
        assertThat(count("select count(*) from payment where order_id = ? and status = 'AUTHORIZED'", id)).isOne();
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() ->
                assertThat(count("select count(*) from shipment where order_id = ?", id)).isOne());
        // Event Publication Registry: the publication is completed and therefore deleted
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() ->
                assertThat(count("select count(*) from event_publication where serialized_event like ?",
                        "%" + id + "%")).isZero());
    }

    @Test
    void notEnoughStockCancelsOrder() throws Exception {
        checkout("c1", "key-1", """
                {"items": [{"productId": 1, "quantity": 1}, {"productId": 3, "quantity": 2}], %s}
                """.formatted(ADDRESS))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.cancellationReason").value("OUT_OF_STOCK"));

        assertThat(available(1)).isEqualTo(100);
        assertThat(available(3)).isEqualTo(1);
        assertThat(count("select count(*) from payment")).isZero();
    }

    @Test
    void declinedPaymentCancelsOrderAndReleasesStock() throws Exception {
        String body = checkout("c1", "key-1", """
                {"items": [{"productId": 4, "quantity": 1}], %s}
                """.formatted(ADDRESS))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.cancellationReason").value("PAYMENT_DECLINED"))
                .andReturn().getResponse().getContentAsString();
        UUID id = UUID.fromString(JsonPath.read(body, "$.id"));

        assertThat(available(4)).isEqualTo(10);
        assertThat(count("select count(*) from reservation where order_id = ? and status = 'RELEASED'", id)).isOne();
        assertThat(count("select count(*) from shipment where order_id = ?", id)).isZero();
    }

    @Test
    void sameIdempotencyKeyReturnsSameOrderWithOnePayment() throws Exception {
        String first = checkout("c1", "key-1", CHECKOUT).andReturn().getResponse().getContentAsString();
        String second = checkout("c1", "key-1", CHECKOUT)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        assertThat((String) JsonPath.read(second, "$.id")).isEqualTo(JsonPath.read(first, "$.id"));
        assertThat(count("select count(*) from orders")).isOne();
        assertThat(count("select count(*) from payment")).isOne();
        assertThat(available(1)).isEqualTo(98);
    }

    @Test
    void sameIdempotencyKeyWithDifferentContentIsUnprocessable() throws Exception {
        checkout("c1", "key-1", CHECKOUT);

        checkout("c1", "key-1", """
                {"items": [{"productId": 1, "quantity": 5}], %s}
                """.formatted(ADDRESS))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.status").value(422));
    }

    @Test
    void customerCanOnlyReadOwnOrders() throws Exception {
        String body = checkout("c1", "key-1", CHECKOUT).andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(body, "$.id");

        mvc.perform(get("/orders/{id}", id).header("X-Customer-Id", "c1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
        mvc.perform(get("/orders/{id}", id).header("X-Customer-Id", "c2"))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidCheckoutIsBadRequest() throws Exception {
        checkout("c1", "key-1", "{\"items\": [], %s}".formatted(ADDRESS))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("The cart is empty"));
        checkout("c1", "key-2", "{\"items\": [{\"productId\": 999, \"quantity\": 1}], %s}".formatted(ADDRESS))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Product 999 does not exist"));
        checkout("c1", "key-3", "{\"items\": [{\"productId\": 1, \"quantity\": 1}]}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("The shipping address is incomplete"));
        assertThat(count("select count(*) from orders")).isZero();
    }

    @Test
    void missingHeadersAreBadRequest() throws Exception {
        mvc.perform(post("/orders").header("Idempotency-Key", "key-1")
                        .contentType(MediaType.APPLICATION_JSON).content(CHECKOUT))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Header X-Customer-Id is missing"));
        mvc.perform(post("/orders").header("X-Customer-Id", "c1")
                        .contentType(MediaType.APPLICATION_JSON).content(CHECKOUT))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownOrMalformedOrderId() throws Exception {
        mvc.perform(get("/orders/{id}", "00000000-0000-0000-0000-000000000000").header("X-Customer-Id", "c1"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Order not found"));
        mvc.perform(get("/orders/{id}", "abc").header("X-Customer-Id", "c1"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void healthIsAvailableAtContractPath() throws Exception {
        mvc.perform(get("/health")).andExpect(status().isOk());
    }

    private ResultActions checkout(final String customer, final String key, final String json) throws Exception {
        return mvc.perform(post("/orders").header("X-Customer-Id", customer).header("Idempotency-Key", key)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private int available(final long productId) {
        return jdbc.queryForObject("select available from stock where product_id = ?", Integer.class, productId);
    }

    private int count(final String sql, final Object... args) {
        return jdbc.queryForObject(sql, Integer.class, args);
    }
}
