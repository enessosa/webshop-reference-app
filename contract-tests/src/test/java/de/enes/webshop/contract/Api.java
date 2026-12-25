package de.enes.webshop.contract;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Minimal HTTP client for the webshop API of the variant under test ({@code BASE_URL}).
 */
final class Api {

    /** Address of the variant under test; the tests are skipped without it. */
    static final String BASE_URL = stripSlash(System.getenv("BASE_URL"));

    static final Map<String, Object> ADDRESS = Map.of("name", "Contract Test", "street", "Lothstraße 64",
            "postalCode", "80335", "city", "München", "country", "DE");

    private static final HttpClient CLIENT = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private Api() {
    }

    /**
     * A response with its body parsed as JSON (or {@code null} if it has none).
     *
     * @param status      HTTP status
     * @param contentType value of the Content-Type header, empty if missing
     * @param location    value of the Location header, empty if missing
     * @param body        the body as JSON, {@code null} if empty or not JSON
     */
    record Response(int status, String contentType, String location, JsonNode body) {
    }

    static Response get(final String path, final String... headers) {
        return send(request(path, headers).GET());
    }

    static Response post(final String path, final Object body, final String... headers) {
        return send(request(path, headers)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body))));
    }

    /** POST /orders for a customer with a key, items as pairs (productId, quantity). */
    static Response checkout(final String customerId, final String key, final long... productIdAndQuantity) {
        List<Map<String, Object>> items = new java.util.ArrayList<>();
        for (int i = 0; i < productIdAndQuantity.length; i += 2) {
            items.add(Map.of("productId", productIdAndQuantity[i], "quantity", productIdAndQuantity[i + 1]));
        }
        return post("/orders", Map.of("items", items, "shippingAddress", ADDRESS),
                "X-Customer-Id", customerId, "Idempotency-Key", key);
    }

    /** A customer no other test run uses, so that the tests can be repeated. */
    static String newCustomer() {
        return "contract-" + UUID.randomUUID().toString().substring(0, 18);
    }

    static String newKey() {
        return UUID.randomUUID().toString();
    }

    private static HttpRequest.Builder request(final String path, final String... headers) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(BASE_URL + path))
                .timeout(Duration.ofSeconds(30));
        for (int i = 0; i < headers.length; i += 2) {
            builder.header(headers[i], headers[i + 1]);
        }
        return builder;
    }

    private static Response send(final HttpRequest.Builder request) {
        try {
            HttpResponse<String> response = CLIENT.send(request.build(), HttpResponse.BodyHandlers.ofString());
            String contentType = response.headers().firstValue("Content-Type").orElse("");
            JsonNode body = response.body().isBlank() || !contentType.contains("json")
                    ? null : JSON.readTree(response.body());
            return new Response(response.statusCode(), contentType,
                    response.headers().firstValue("Location").orElse(""), body);
        } catch (IOException e) {
            throw new IllegalStateException("Request to " + BASE_URL + " failed", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    private static String stripSlash(final String url) {
        return url == null || !url.endsWith("/") ? url : url.substring(0, url.length() - 1);
    }
}
