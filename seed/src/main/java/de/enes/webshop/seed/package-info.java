/**
 * Deterministic seed data generator. Every run produces the same data set
 * (fixed random seed), so all variants are measured against identical data.
 *
 * <ul>
 *   <li>{@link de.enes.webshop.seed.SeedGenerator} creates the data in memory (no database).</li>
 *   <li>{@link de.enes.webshop.seed.SeedWriter} replaces the content of the tables with it (JDBC).</li>
 *   <li>{@link de.enes.webshop.seed.Seed} is the entry point ({@code java -jar seed.jar}).</li>
 * </ul>
 *
 * <p>The schema itself comes from the Flyway migrations of the application, so the application
 * must have started once before the seed runs.
 */
package de.enes.webshop.seed;
