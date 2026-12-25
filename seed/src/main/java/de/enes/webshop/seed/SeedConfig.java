package de.enes.webshop.seed;

/**
 * Size and random seed of the data set. All variants and runs use {@link #DEFAULT}.
 *
 * @param randomSeed fixed seed of the random generator, makes the data reproducible
 * @param products   number of products (ids 1 … products)
 * @param customers  number of customers ({@code customer-1} … {@code customer-<customers>})
 * @param orders     number of historical orders
 */
public record SeedConfig(long randomSeed, int products, int customers, int orders) {

    /** The data set of the studies: 10,000 products, 1,000 customers, 50,000 orders. */
    public static final SeedConfig DEFAULT = new SeedConfig(42, 10_000, 1_000, 50_000);

    public SeedConfig {
        if (products < 2 || customers < 1 || orders < 0) {
            throw new IllegalArgumentException("At least 2 products and 1 customer are needed");
        }
    }
}
