package de.enes.webshop.seed;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Writes a small data set into PostgreSQL with the schema of the application (its Flyway
 * migrations), so that a change of the schema without a change of the seed is noticed.
 */
class SeedWriterTest {

    private static final Path MIGRATIONS = Path.of("../db/migration");
    private static final SeedConfig SMALL = new SeedConfig(42, 50, 10, 200);

    private static PostgreSQLContainer postgres;
    private static Connection connection;

    @BeforeAll
    static void startDatabase() throws Exception {
        postgres = new PostgreSQLContainer("postgres:18.6");
        postgres.start();
        connection = DriverManager.getConnection(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
        try (Stream<Path> files = Files.list(MIGRATIONS); Statement statement = connection.createStatement()) {
            for (Path file : files.sorted().toList()) {
                statement.execute(read(file));
            }
        }
    }

    @AfterAll
    static void stopDatabase() throws SQLException {
        connection.close();
        postgres.stop();
    }

    @Test
    void writesAllTablesAndReplacesOldData() throws SQLException {
        SeedData data = SeedGenerator.generate(SMALL);
        SeedWriter writer = new SeedWriter(connection);

        writer.replaceAll(data);
        writer.replaceAll(data);   // a second run replaces instead of adding

        long confirmed = data.orders().stream().filter(o -> o.status() == SeedData.Status.CONFIRMED).count();
        long outOfStock = data.orders().stream()
                .filter(o -> o.cancellationReason() == SeedData.CancellationReason.OUT_OF_STOCK).count();
        long lines = data.orders().stream().mapToLong(o -> o.lines().size()).sum();

        assertThat(count("product")).isEqualTo(50);
        assertThat(count("stock")).isEqualTo(50);
        assertThat(count("orders")).isEqualTo(200);
        assertThat(count("order_line")).isEqualTo(lines);
        assertThat(count("shipment")).isEqualTo(confirmed);
        assertThat(count("payment")).isEqualTo(200 - outOfStock);
        assertThat(count("reservation")).isEqualTo(200 - outOfStock);
        assertThat(scalar("select count(*) from orders where id = '" + SeedGenerator.EXAMPLE_ORDER_ID + "'"))
                .isOne();
    }

    private static long count(final String table) throws SQLException {
        return scalar("select count(*) from " + table);
    }

    private static long scalar(final String sql) throws SQLException {
        try (Statement statement = connection.createStatement(); ResultSet result = statement.executeQuery(sql)) {
            result.next();
            return result.getLong(1);
        }
    }

    private static String read(final Path file) {
        try {
            return Files.readString(file);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
