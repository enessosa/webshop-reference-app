package de.enes.webshop.customer.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.core.HttpHeaders;
import java.lang.reflect.Proxy;
import java.util.Map;
import org.junit.jupiter.api.Test;

class HeaderCurrentCustomerProviderTest {

    @Test
    void readsCustomerFromHeader() {
        assertThat(new HeaderCurrentCustomerProvider(AuthMode.NONE).currentCustomer(headers("customer-7")))
                .isEqualTo("customer-7");
    }

    @Test
    void missingOrTooLongHeaderIsBadRequest() {
        HeaderCurrentCustomerProvider provider = new HeaderCurrentCustomerProvider(AuthMode.NONE);

        assertThatThrownBy(() -> provider.currentCustomer(headers(null))).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> provider.currentCustomer(headers("x".repeat(65))))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void refusesToStartWithModeThatIsNotImplemented() {
        assertThatIllegalStateException().isThrownBy(() -> new HeaderCurrentCustomerProvider(AuthMode.ZERO_TRUST))
                .withMessageContaining("AUTH_MODE");
    }

    /** Headers with only {@code X-Customer-Id}; HttpHeaders has no simple implementation to use here. */
    private static HttpHeaders headers(final String customer) {
        Map<String, String> values = customer == null ? Map.of() : Map.of("X-Customer-Id", customer);
        return (HttpHeaders) Proxy.newProxyInstance(HttpHeaders.class.getClassLoader(),
                new Class<?>[] {HttpHeaders.class}, (proxy, method, args) -> {
                    if (method.getName().equals("getHeaderString")) {
                        return values.get((String) args[0]);
                    }
                    throw new UnsupportedOperationException(method.getName());
                });
    }
}
