package de.enes.webshop.customer.web;

import de.enes.webshop.customer.CurrentCustomerProvider;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/**
 * Takes the customer id from the header {@code X-Customer-Id} ({@code AUTH_MODE=none}).
 *
 * <p>Any other mode stops the start of the application: a measurement must never run with a
 * different authentication than it states.
 */
@Component
class HeaderCurrentCustomerProvider implements CurrentCustomerProvider {

    /** Same limit as the column {@code orders.customer_id}. */
    private static final int MAX_LENGTH = 64;

    HeaderCurrentCustomerProvider(@Value("${webshop.auth-mode}") final AuthMode authMode) {
        if (authMode != AuthMode.NONE) {
            throw new IllegalStateException("AUTH_MODE=" + authMode + " is not implemented yet; use AUTH_MODE=none");
        }
    }

    @Override
    public String currentCustomer(final HttpServletRequest request) {
        String customer = request.getHeader(CUSTOMER_HEADER);
        if (customer == null || customer.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Header " + CUSTOMER_HEADER + " is missing");
        }
        if (customer.length() > MAX_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Header " + CUSTOMER_HEADER + " is longer than " + MAX_LENGTH);
        }
        return customer;
    }
}
