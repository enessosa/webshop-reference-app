package de.enes.webshop.shared;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;
import java.util.Objects;

/**
 * An amount of money in euros, with exactly two decimal places.
 *
 * @param amount   the amount, never negative
 * @param currency always EUR
 */
public record Money(BigDecimal amount, Currency currency) implements Comparable<Money> {

    /** The only supported currency. */
    public static final Currency EUR = Currency.getInstance("EUR");

    /** Zero euros. */
    public static final Money ZERO = euros(BigDecimal.ZERO);

    public Money {
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(currency, "currency");
        if (!EUR.equals(currency)) {
            throw new IllegalArgumentException("Only EUR is supported, got " + currency);
        }
        if (amount.signum() < 0) {
            throw new IllegalArgumentException("Amount must not be negative: " + amount);
        }
        try {
            amount = amount.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException("Amount must have at most two decimal places: " + amount, e);
        }
    }

    /**
     * Creates an amount in euros.
     *
     * @param amount the amount, at most two decimal places
     * @return the money
     */
    public static Money euros(final BigDecimal amount) {
        return new Money(amount, EUR);
    }

    /**
     * Creates an amount in euros.
     *
     * @param amount the amount as text, e.g. {@code "19.99"}
     * @return the money
     */
    public static Money euros(final String amount) {
        return euros(new BigDecimal(amount));
    }

    /**
     * Adds two amounts.
     *
     * @param other the amount to add
     * @return the sum
     */
    public Money plus(final Money other) {
        return euros(amount.add(other.amount));
    }

    /**
     * Multiplies the amount, e.g. unit price × quantity.
     *
     * @param factor the factor, not negative
     * @return the product
     */
    public Money times(final int factor) {
        return euros(amount.multiply(BigDecimal.valueOf(factor)));
    }

    /**
     * Checks whether this amount is greater than the other one.
     *
     * @param other the amount to compare with
     * @return true if this amount is greater
     */
    public boolean isGreaterThan(final Money other) {
        return compareTo(other) > 0;
    }

    @Override
    public int compareTo(final Money other) {
        return amount.compareTo(other.amount);
    }

    @Override
    public String toString() {
        return amount.toPlainString() + " " + currency.getCurrencyCode();
    }
}
