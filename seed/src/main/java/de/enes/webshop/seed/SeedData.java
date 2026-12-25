package de.enes.webshop.seed;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

/**
 * The generated data set, as rows of the database tables (no domain classes: the seed writes
 * the tables directly, the same way for every variant).
 *
 * @param products the products with their stock
 * @param orders   the historical orders
 */
public record SeedData(List<Product> products, List<Order> orders) {

    /** Order status as stored in the table {@code orders}. */
    public enum Status { CONFIRMED, CANCELLED }

    /** Why an order was cancelled. */
    public enum CancellationReason { OUT_OF_STOCK, PAYMENT_DECLINED }

    /**
     * A product and its current stock.
     *
     * @param id          id, 1 … n
     * @param name        name
     * @param description description (searched together with the name)
     * @param price       price in EUR, two decimal places
     * @param stock       pieces available
     */
    public record Product(long id, String name, String description, BigDecimal price, int stock) {
    }

    /**
     * Shipping address of a customer.
     *
     * @param name       recipient
     * @param street     street and number
     * @param postalCode postal code
     * @param city       city
     * @param country    ISO 3166-1 alpha-2 code
     */
    public record Address(String name, String street, String postalCode, String city, String country) {
    }

    /**
     * One line of an order.
     *
     * @param productId the product
     * @param quantity  pieces
     * @param unitPrice price of one piece when the order was placed
     */
    public record Line(long productId, int quantity, BigDecimal unitPrice) {
    }

    /**
     * A historical order. Confirmed orders have an authorised payment, a reservation and a
     * shipment; declined ones a declined payment and a released reservation; out-of-stock ones
     * neither.
     *
     * @param id                 id
     * @param customerId         customer
     * @param idempotencyKey     idempotency key, unique per customer
     * @param lines              order lines
     * @param totalPrice         sum of the lines
     * @param address            shipping address
     * @param status             status
     * @param cancellationReason reason if cancelled, otherwise {@code null}
     * @param createdAt          when the order was placed
     */
    public record Order(UUID id, String customerId, String idempotencyKey, List<Line> lines,
                        BigDecimal totalPrice, Address address, Status status,
                        CancellationReason cancellationReason, Instant createdAt) {
    }

    /**
     * SHA-256 over all rows. Equal fingerprints mean equal data; it is printed after every run,
     * so measurements can show which data set they used.
     *
     * @return the fingerprint as hex string
     */
    public String fingerprint() {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            products.forEach(p -> digest.update(p.toString().getBytes(StandardCharsets.UTF_8)));
            orders.forEach(o -> digest.update(o.toString().getBytes(StandardCharsets.UTF_8)));
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
