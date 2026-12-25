package de.enes.webshop.seed;

import static org.assertj.core.api.Assertions.assertThat;

import de.enes.webshop.seed.SeedData.CancellationReason;
import de.enes.webshop.seed.SeedData.Order;
import de.enes.webshop.seed.SeedData.Product;
import de.enes.webshop.seed.SeedData.Status;
import java.math.BigDecimal;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class SeedGeneratorTest {

    private static final SeedData DATA = SeedGenerator.generate(SeedConfig.DEFAULT);

    @Test
    void sameConfigGivesSameData() {
        SeedData again = SeedGenerator.generate(SeedConfig.DEFAULT);

        assertThat(again).isEqualTo(DATA);
        assertThat(again.fingerprint()).isEqualTo(DATA.fingerprint());
    }

    @Test
    void otherRandomSeedGivesOtherData() {
        SeedData other = SeedGenerator.generate(new SeedConfig(7, 10_000, 1_000, 50_000));

        assertThat(other.fingerprint()).isNotEqualTo(DATA.fingerprint());
    }

    @Test
    void hasTheSizeOfTheStudies() {
        assertThat(DATA.products()).hasSize(10_000);
        assertThat(DATA.orders()).hasSize(50_000);
        assertThat(DATA.orders().stream().map(Order::customerId).distinct()).hasSize(1_000);
        assertThat(DATA.products()).extracting(Product::id).startsWith(1L, 2L).endsWith(10_000L);
    }

    @Test
    void pricesAndStockAreInRange() {
        assertThat(DATA.products()).allSatisfy(product -> {
            assertThat(product.price()).isBetween(new BigDecimal("1.00"), new BigDecimal("500.00"));
            assertThat(product.price().scale()).isEqualTo(2);
            assertThat(product.stock()).isBetween(1_000, 10_000);
        });
    }

    @Test
    void someProductsMatchTheContractSearchExample() {
        assertThat(DATA.products()).anyMatch(p -> p.description().contains("porcelain"));
    }

    @Test
    void ordersFollowTheCheckoutRules() {
        assertThat(DATA.orders()).allSatisfy(order -> {
            assertThat(order.lines()).isNotEmpty();
            boolean aboveLimit = order.totalPrice().compareTo(SeedGenerator.PAYMENT_LIMIT) > 0;
            if (aboveLimit) {
                assertThat(order.cancellationReason()).isEqualTo(CancellationReason.PAYMENT_DECLINED);
            }
            assertThat(order.status() == Status.CANCELLED).isEqualTo(order.cancellationReason() != null);
        });
        var byStatus = DATA.orders().stream().collect(Collectors.groupingBy(
                order -> String.valueOf(order.cancellationReason()), Collectors.counting()));
        assertThat(byStatus).containsKeys("null", "OUT_OF_STOCK", "PAYMENT_DECLINED");
    }

    @Test
    void idempotencyKeysAreUniquePerCustomer() {
        assertThat(DATA.orders().stream().map(o -> o.customerId() + "/" + o.idempotencyKey()).distinct())
                .hasSize(DATA.orders().size());
        assertThat(DATA.orders().stream().map(Order::id).distinct()).hasSize(DATA.orders().size());
    }

    @Test
    void containsTheOrderOfTheContractExample() {
        assertThat(DATA.orders()).filteredOn(o -> o.id().equals(SeedGenerator.EXAMPLE_ORDER_ID))
                .singleElement()
                .satisfies(order -> {
                    assertThat(order.customerId()).isEqualTo("customer-1");
                    assertThat(order.status()).isEqualTo(Status.CONFIRMED);
                });
    }
}
