package de.enes.webshop.customer.web;

import de.enes.webshop.customer.CurrentCustomerProvider;
import io.quarkus.runtime.Startup;
import jakarta.inject.Singleton;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.core.HttpHeaders;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * Takes the customer id from the header {@code X-Customer-Id} ({@code AUTH_MODE=none}).
 *
 * <p>Any other mode stops the start of the application: a measurement must never run with a
 * different authentication than it states. {@code @Startup} creates the bean at startup (Quarkus
 * creates beans lazily, Spring eagerly), so the check happens before the first request.
 */
@Startup
@Singleton
class HeaderCurrentCustomerProvider implements CurrentCustomerProvider {

    /** Same limit as the column {@code orders.customer_id}. */
    private static final int MAX_LENGTH = 64;

    HeaderCurrentCustomerProvider(@ConfigProperty(name = "webshop.auth-mode") final AuthMode authMode) {
        if (authMode != AuthMode.NONE) {
            throw new IllegalStateException("AUTH_MODE=" + authMode + " is not implemented yet; use AUTH_MODE=none");
        }
    }

    @Override
    public String currentCustomer(final HttpHeaders headers) {
        String customer = headers.getHeaderString(CUSTOMER_HEADER);
        if (customer == null || customer.isBlank()) {
            throw new BadRequestException("Header " + CUSTOMER_HEADER + " is missing");
        }
        if (customer.length() > MAX_LENGTH) {
            throw new BadRequestException("Header " + CUSTOMER_HEADER + " is longer than " + MAX_LENGTH);
        }
        return customer;
    }
}
