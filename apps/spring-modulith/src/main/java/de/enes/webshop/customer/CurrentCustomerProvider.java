package de.enes.webshop.customer;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Determines the customer who sends the current request.
 *
 * <p>For now from the header {@code X-Customer-Id} ({@code AUTH_MODE=none}); later from a JWT
 * ({@code AUTH_MODE=zero-trust}). Controllers only depend on this interface.
 */
public interface CurrentCustomerProvider {

    /** The header that carries the customer id when {@code AUTH_MODE=none}. */
    String CUSTOMER_HEADER = "X-Customer-Id";

    /**
     * Returns the id of the current customer.
     *
     * @param request the current request
     * @return the customer id, never blank
     * @throws org.springframework.web.server.ResponseStatusException with status 400 if it is missing
     */
    String currentCustomer(HttpServletRequest request);
}
