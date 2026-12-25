/**
 * Contract tests: every variant must pass this suite before it is measured.
 *
 * <p>The tests only use HTTP and the seed data (see the module {@code seed}), so they run
 * unchanged against every variant: {@code BASE_URL=http://localhost:8080 mvn -pl contract-tests verify}.
 * They create new orders with random customers and keys and therefore can be repeated.
 */
package de.enes.webshop.contract;
