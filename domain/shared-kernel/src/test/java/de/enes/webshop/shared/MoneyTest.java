package de.enes.webshop.shared;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.math.BigDecimal;
import java.util.Currency;
import org.junit.jupiter.api.Test;

class MoneyTest {

    @Test
    void normalisesToTwoDecimalPlaces() {
        assertThat(Money.euros("10")).isEqualTo(Money.euros("10.00"));
        assertThat(Money.euros("10").amount()).isEqualByComparingTo("10.00");
        assertThat(Money.euros("10").amount().scale()).isEqualTo(2);
    }

    @Test
    void addsAndMultiplies() {
        assertThat(Money.euros("1.50").plus(Money.euros("2.25"))).isEqualTo(Money.euros("3.75"));
        assertThat(Money.euros("19.99").times(3)).isEqualTo(Money.euros("59.97"));
    }

    @Test
    void compares() {
        assertThat(Money.euros("5000.01").isGreaterThan(Money.euros("5000.00"))).isTrue();
        assertThat(Money.euros("5000.00").isGreaterThan(Money.euros("5000.00"))).isFalse();
    }

    @Test
    void rejectsInvalidAmounts() {
        assertThatIllegalArgumentException().isThrownBy(() -> Money.euros("-1"));
        assertThatIllegalArgumentException().isThrownBy(() -> Money.euros("1.005"));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new Money(BigDecimal.ONE, Currency.getInstance("USD")));
    }
}
