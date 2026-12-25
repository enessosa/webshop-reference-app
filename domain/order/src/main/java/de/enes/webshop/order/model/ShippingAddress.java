package de.enes.webshop.order.model;

/**
 * The address an order is shipped to.
 *
 * @param name       the recipient
 * @param street     street and house number
 * @param postalCode the postal code
 * @param city       the city
 * @param country    the country as ISO 3166-1 alpha-2 code, e.g. {@code DE}
 */
public record ShippingAddress(String name, String street, String postalCode, String city, String country) {

    /**
     * Checks that all fields are filled in.
     *
     * @return true if no field is blank
     */
    public boolean hasAllFields() {
        return filled(name) && filled(street) && filled(postalCode) && filled(city) && filled(country);
    }

    private static boolean filled(final String value) {
        return value != null && !value.isBlank();
    }
}
