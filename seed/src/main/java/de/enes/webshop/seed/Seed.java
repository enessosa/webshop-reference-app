package de.enes.webshop.seed;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Entry point: fills the database given by the same environment variables as the application.
 *
 * <pre>
 * java -jar seed/target/seed.jar
 * DB_URL=jdbc:postgresql://host:5432/webshop DB_USER=… DB_PASSWORD=… java -jar seed.jar
 * </pre>
 *
 * <p>The application must have started once before, because its Flyway migrations create the schema.
 */
public final class Seed {

    private Seed() {
    }

    public static void main(final String[] args) throws SQLException {
        String url = env("DB_URL", "jdbc:postgresql://localhost:5432/webshop");
        Properties properties = new Properties();
        properties.setProperty("user", env("DB_USER", "webshop"));
        properties.setProperty("password", env("DB_PASSWORD", "webshop"));
        properties.setProperty("reWriteBatchedInserts", "true");   // one multi-row insert per batch

        long start = System.nanoTime();
        SeedData data = SeedGenerator.generate(SeedConfig.DEFAULT);
        try (Connection connection = DriverManager.getConnection(url, properties)) {
            new SeedWriter(connection).replaceAll(data);
        }
        System.out.printf("Seed written to %s: %d products, %d orders in %d ms%nFingerprint: %s%n",
                url, data.products().size(), data.orders().size(), (System.nanoTime() - start) / 1_000_000,
                data.fingerprint());
    }

    private static String env(final String name, final String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }
}
