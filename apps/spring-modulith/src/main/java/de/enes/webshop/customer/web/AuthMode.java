package de.enes.webshop.customer.web;

/**
 * How the current customer is determined ({@code AUTH_MODE}).
 */
enum AuthMode {
    /** The customer id comes from the header {@code X-Customer-Id}, without any check. */
    NONE,
    /** Every deployable validates a JWT itself (Study 03). Not implemented yet. */
    ZERO_TRUST
}
