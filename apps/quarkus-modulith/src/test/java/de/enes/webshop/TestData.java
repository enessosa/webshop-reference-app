package de.enes.webshop;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import javax.sql.DataSource;

/**
 * Loads {@code db/test-data.sql}, the same fixed test data as in the Spring variant ({@code @Sql}).
 */
public final class TestData {

    private TestData() {
    }

    /**
     * Replaces all data with the test data.
     *
     * @param dataSource the database of the application
     */
    public static void load(final DataSource dataSource) {
        try (InputStream in = TestData.class.getResourceAsStream("/test-data.sql");
             Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement()) {
            String sql = new String(in.readAllBytes(), StandardCharsets.UTF_8).replaceAll("(?m)^--.*$", "");
            statement.execute("delete from event_publication");
            for (String part : sql.split(";")) {
                if (!part.isBlank()) {
                    statement.execute(part);
                }
            }
        } catch (IOException | SQLException e) {
            throw new IllegalStateException("Cannot load test data", e);
        }
    }
}
