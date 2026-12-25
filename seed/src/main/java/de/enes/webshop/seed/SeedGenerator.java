package de.enes.webshop.seed;

import de.enes.webshop.seed.SeedData.Address;
import de.enes.webshop.seed.SeedData.CancellationReason;
import de.enes.webshop.seed.SeedData.Line;
import de.enes.webshop.seed.SeedData.Order;
import de.enes.webshop.seed.SeedData.Product;
import de.enes.webshop.seed.SeedData.Status;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * Creates the seed data. Only {@link Random} with a fixed seed is used, in a fixed order, so
 * the same {@link SeedConfig} always gives exactly the same data (see {@link SeedData#fingerprint()}).
 *
 * <p>Properties the tests and load tests rely on:
 * <ul>
 *   <li>Prices are between 1.00 and 500.00 EUR, the stock between 1,000 and 10,000 pieces.</li>
 *   <li>About 1 % of the orders are bulk orders above {@link #PAYMENT_LIMIT}; they are declined,
 *       as in the payment domain. About 2 % of the others are cancelled as out of stock.</li>
 *   <li>The order of the contract example ({@link #EXAMPLE_ORDER_ID}, {@code customer-1},
 *       products 1 and 2) always exists, so {@code GET /orders/{id}} of {@code api/openapi.yaml}
 *       can be tested against every variant.</li>
 * </ul>
 */
public final class SeedGenerator {

    /** Id of the order used by the example "existing-order" in {@code api/openapi.yaml}. */
    public static final UUID EXAMPLE_ORDER_ID = UUID.fromString("7d1f8a52-3c4e-4b8e-9a61-2f0d5c9e1b47");
    /** Same limit as in the payment domain: larger amounts are declined. */
    public static final BigDecimal PAYMENT_LIMIT = new BigDecimal("5000.00");
    /** Orders are spread over 300 days from this date on. */
    static final Instant FIRST_ORDER = Instant.parse("2026-01-01T00:00:00Z");

    private static final String[] ADJECTIVES = {"Classic", "Modern", "Rustic", "Compact", "Elegant", "Sturdy",
        "Vintage", "Minimal", "Large", "Small", "Handmade", "Nordic", "Premium", "Everyday", "Travel"};
    private static final String[] MATERIALS = {"porcelain", "glass", "steel", "oak", "bamboo", "cotton",
        "linen", "leather", "ceramic", "copper", "wool", "cork", "marble", "walnut", "stoneware"};
    private static final String[] NOUNS = {"mug", "tea pot", "plate", "bowl", "lamp", "chair", "table",
        "vase", "cushion", "blanket", "shelf", "clock", "tray", "jug", "candle holder", "basket", "mirror",
        "knife", "pan", "cutting board"};
    private static final String[] COLOURS = {"white", "black", "grey", "blue", "green", "red", "natural",
        "beige", "yellow", "brown"};
    private static final String[] FIRST_NAMES = {"Anna", "Ben", "Clara", "David", "Elif", "Felix", "Greta",
        "Hannah", "Ilyas", "Jonas", "Lena", "Mehmet", "Nora", "Paul", "Sophie", "Tim", "Yusuf", "Zoe"};
    private static final String[] LAST_NAMES = {"Müller", "Schmidt", "Schneider", "Fischer", "Weber",
        "Yılmaz", "Wagner", "Becker", "Hoffmann", "Schulz", "Koch", "Richter", "Klein", "Wolf", "Kaya"};
    private static final String[] STREETS = {"Hauptstraße", "Bahnhofstraße", "Schulstraße", "Gartenweg",
        "Lothstraße", "Lindenallee", "Bergstraße", "Kirchplatz", "Am Markt", "Rosenweg"};
    private static final String[] CITIES = {"München", "Berlin", "Hamburg", "Köln", "Frankfurt am Main",
        "Stuttgart", "Leipzig", "Nürnberg", "Augsburg", "Regensburg"};

    private static final int MAX_LINES = 4;
    private static final int MAX_QUANTITY = 3;
    private static final int OUT_OF_STOCK_PERCENT = 2;
    private static final int BULK_PERCENT = 1;
    private static final long ORDER_PERIOD_SECONDS = Duration.ofDays(300).toSeconds();

    private SeedGenerator() {
    }

    /**
     * Generates the data set.
     *
     * @param config size and random seed
     * @return the data, always the same for the same config
     */
    public static SeedData generate(final SeedConfig config) {
        Random random = new Random(config.randomSeed());
        List<Product> products = products(random, config.products());
        List<Address> addresses = addresses(random, config.customers());

        List<Order> orders = new ArrayList<>(config.orders());
        if (config.orders() > 0) {
            orders.add(exampleOrder(products, addresses.getFirst()));
        }
        for (int n = 1; n < config.orders(); n++) {
            int customer = 1 + random.nextInt(config.customers());
            orders.add(order(random, n, "customer-" + customer, addresses.get(customer - 1), products));
        }
        return new SeedData(List.copyOf(products), List.copyOf(orders));
    }

    /**
     * Derives a stable id from a name, so that ids of payments, shipments etc. do not depend on chance.
     *
     * @param name unique name, e.g. {@code payment-<order id>}
     * @return a name-based UUID
     */
    static UUID id(final String name) {
        return UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8));
    }

    private static List<Product> products(final Random random, final int count) {
        List<Product> products = new ArrayList<>(count);
        for (long id = 1; id <= count; id++) {
            String adjective = pick(random, ADJECTIVES);
            String material = pick(random, MATERIALS);
            String noun = pick(random, NOUNS);
            String colour = pick(random, COLOURS);
            BigDecimal price = BigDecimal.valueOf(100 + random.nextInt(49_901), 2);   // 1.00 … 500.00
            int stock = 1_000 + random.nextInt(9_001);                                  // 1,000 … 10,000
            products.add(new Product(id, adjective + " " + material + " " + noun,
                    capitalize(colour) + " " + noun + " made of " + material + ", item " + id, price, stock));
        }
        return products;
    }

    private static List<Address> addresses(final Random random, final int count) {
        List<Address> addresses = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            addresses.add(new Address(pick(random, FIRST_NAMES) + " " + pick(random, LAST_NAMES),
                    pick(random, STREETS) + " " + (1 + random.nextInt(120)),
                    String.format("%05d", 10_000 + random.nextInt(89_999)),
                    pick(random, CITIES), "DE"));
        }
        return addresses;
    }

    private static Order order(final Random random, final int n, final String customerId, final Address address,
                               final List<Product> products) {
        int lineCount = 1 + random.nextInt(MAX_LINES);
        Set<Integer> chosen = new LinkedHashSet<>();
        while (chosen.size() < lineCount) {
            chosen.add(random.nextInt(products.size()));
        }
        boolean bulk = random.nextInt(100) < BULK_PERCENT;
        List<Line> lines = new ArrayList<>(lineCount);
        for (int index : chosen) {
            Product product = products.get(index);
            int quantity = 1 + random.nextInt(MAX_QUANTITY);
            if (bulk && lines.isEmpty()) {
                // more pieces than the payment limit allows, so the order is declined
                quantity = PAYMENT_LIMIT.divideToIntegralValue(product.price()).intValue() + 1 + quantity;
            }
            lines.add(new Line(product.id(), quantity, product.price()));
        }
        BigDecimal total = total(lines);
        Instant createdAt = FIRST_ORDER.plusSeconds(Math.floorMod(random.nextLong(), ORDER_PERIOD_SECONDS));
        boolean outOfStock = random.nextInt(100) < OUT_OF_STOCK_PERCENT;

        CancellationReason reason = total.compareTo(PAYMENT_LIMIT) > 0 ? CancellationReason.PAYMENT_DECLINED
                : outOfStock ? CancellationReason.OUT_OF_STOCK : null;
        return new Order(id("order-" + n), customerId, "seed-" + n, List.copyOf(lines), total, address,
                reason == null ? Status.CONFIRMED : Status.CANCELLED, reason, createdAt);
    }

    private static Order exampleOrder(final List<Product> products, final Address address) {
        List<Line> lines = List.of(new Line(1, 2, products.get(0).price()), new Line(2, 1, products.get(1).price()));
        return new Order(EXAMPLE_ORDER_ID, "customer-1", "existing-order", lines, total(lines), address,
                Status.CONFIRMED, null, FIRST_ORDER);
    }

    private static BigDecimal total(final List<Line> lines) {
        return lines.stream()
                .map(line -> line.unitPrice().multiply(BigDecimal.valueOf(line.quantity())))
                .reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
    }

    private static String pick(final Random random, final String[] values) {
        return values[random.nextInt(values.length)];
    }

    private static String capitalize(final String word) {
        return Character.toUpperCase(word.charAt(0)) + word.substring(1);
    }
}
