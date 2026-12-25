package de.enes.webshop.product.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import de.enes.webshop.product.model.InsufficientStockException;
import de.enes.webshop.product.model.Product;
import de.enes.webshop.product.model.ProductPage;
import de.enes.webshop.product.model.Reservation;
import de.enes.webshop.product.model.ReservationItem;
import de.enes.webshop.product.model.ReservationStatus;
import de.enes.webshop.product.model.Stock;
import de.enes.webshop.shared.Money;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ProductServiceTest {

    private static final UUID ORDER = UUID.fromString("00000000-0000-0000-0000-000000000001");

    private final InMemoryProductRepositories.Products products = new InMemoryProductRepositories.Products();
    private final InMemoryProductRepositories.Stocks stock = new InMemoryProductRepositories.Stocks();
    private final InMemoryProductRepositories.Reservations reservations =
            new InMemoryProductRepositories.Reservations();
    private final ProductService service = new ProductService(products, stock, reservations);

    @BeforeEach
    void catalogue() {
        products.add(new Product(1, "Coffee mug", "White porcelain", Money.euros("9.99")));
        products.add(new Product(2, "Tea pot", "Glass, 1 litre", Money.euros("24.50")));
        products.add(new Product(3, "Espresso cup", "Porcelain, set of two", Money.euros("12.00")));
        stock.put(1, 5);
        stock.put(2, 1);
        stock.put(3, 0);
    }

    @Test
    void reservesAllItemsAndReducesStock() {
        Reservation reservation = service.reserve(ORDER,
                List.of(new ReservationItem(1, 2), new ReservationItem(2, 1)));

        assertThat(reservation.status()).isEqualTo(ReservationStatus.RESERVED);
        assertThat(stock.available(1)).isEqualTo(3);
        assertThat(stock.available(2)).isZero();
    }

    @Test
    void reservesNothingIfOneItemIsMissing() {
        assertThatThrownBy(() -> service.reserve(ORDER,
                List.of(new ReservationItem(1, 2), new ReservationItem(3, 1), new ReservationItem(99, 1))))
                .isInstanceOfSatisfying(InsufficientStockException.class,
                        e -> assertThat(e.productIds()).containsExactly(3L, 99L));

        assertThat(stock.available(1)).isEqualTo(5);
        assertThat(reservations.count()).isZero();
    }

    @Test
    void reservingTwiceForTheSameOrderReturnsTheExistingReservation() {
        Reservation first = service.reserve(ORDER, List.of(new ReservationItem(1, 2)));
        Reservation second = service.reserve(ORDER, List.of(new ReservationItem(1, 2)));

        assertThat(second).isEqualTo(first);
        assertThat(stock.available(1)).isEqualTo(3);
        assertThat(reservations.count()).isEqualTo(1);
    }

    @Test
    void releaseGivesStockBackAndCanBeRepeated() {
        service.reserve(ORDER, List.of(new ReservationItem(1, 2)));

        service.release(ORDER);
        service.release(ORDER);

        assertThat(stock.available(1)).isEqualTo(5);
        assertThat(reservations.findByOrderId(ORDER)).get()
                .extracting(Reservation::status).isEqualTo(ReservationStatus.RELEASED);
    }

    @Test
    void releaseWithoutReservationDoesNothing() {
        service.release(ORDER);

        assertThat(stock.available(1)).isEqualTo(5);
        assertThat(reservations.count()).isZero();
    }

    @Test
    void rejectsInvalidReservations() {
        assertThatIllegalArgumentException().isThrownBy(() -> service.reserve(ORDER, List.of()));
        assertThatIllegalArgumentException().isThrownBy(() -> service.reserve(ORDER,
                List.of(new ReservationItem(1, 1), new ReservationItem(1, 1))));
        assertThatIllegalArgumentException().isThrownBy(() -> new ReservationItem(1, 0));
    }

    @Test
    void stockIsNeverNegative() {
        assertThatIllegalArgumentException().isThrownBy(() -> new Stock(1, 0).reserve(1));
    }

    @Test
    void listsAndSearchesPageByPage() {
        ProductPage page = service.listProducts(0);
        assertThat(page.items()).extracting(Product::id).containsExactly(1L, 2L, 3L);
        assertThat(page.totalItems()).isEqualTo(3);

        assertThat(service.searchProducts("porcelain", 0).items()).extracting(Product::id).containsExactly(1L, 3L);
        assertThat(service.searchProducts("POT", 0).items()).extracting(Product::id).containsExactly(2L);
        assertThat(service.listProducts(1).items()).isEmpty();
    }

    @Test
    void rejectsInvalidQueries() {
        assertThatIllegalArgumentException().isThrownBy(() -> service.searchProducts(" ", 0));
        assertThatIllegalArgumentException().isThrownBy(() -> service.listProducts(-1));
    }

    @Test
    void findsProducts() {
        assertThat(service.findProduct(2)).get().extracting(Product::name).isEqualTo("Tea pot");
        assertThat(service.findProduct(42)).isEmpty();
        assertThat(service.findProducts(List.of(1L, 42L))).extracting(Product::id).containsExactly(1L);
    }
}
