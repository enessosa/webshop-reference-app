package de.enes.webshop.customer.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class HeaderCurrentCustomerProviderTest {

    @Test
    void readsCustomerFromHeader() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Customer-Id", "customer-7");

        assertThat(new HeaderCurrentCustomerProvider(AuthMode.NONE).currentCustomer(request)).isEqualTo("customer-7");
    }

    @Test
    void refusesToStartWithModeThatIsNotImplemented() {
        assertThatIllegalStateException().isThrownBy(() -> new HeaderCurrentCustomerProvider(AuthMode.ZERO_TRUST))
                .withMessageContaining("AUTH_MODE");
    }
}
