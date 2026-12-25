package de.enes.webshop.seed;

import de.enes.webshop.seed.SeedData.Address;
import de.enes.webshop.seed.SeedData.CancellationReason;
import de.enes.webshop.seed.SeedData.Line;
import de.enes.webshop.seed.SeedData.Order;
import de.enes.webshop.seed.SeedData.Product;
import de.enes.webshop.seed.SeedData.Status;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.List;

/**
 * Replaces the content of all tables with the seed data, in one transaction: afterwards the
 * database holds exactly the data set, also if it was used for a load test before.
 *
 * <p>Writes the tables of the schema in {@code db/migration};
 * line numbers start at 0 as in the JPA mapping ({@code @OrderColumn}).
 */
public final class SeedWriter {

    private static final int BATCH_SIZE = 1_000;
    private static final String TABLES = "shipment, payment, order_line, orders, reservation_item, reservation, "
            + "stock, product, event_publication, event_publication_archive";

    private final Connection connection;

    /**
     * @param connection an open connection; auto-commit is switched off while writing
     */
    public SeedWriter(final Connection connection) {
        this.connection = connection;
    }

    /**
     * Deletes all rows and writes the data set.
     *
     * @param data the data to write
     * @throws SQLException if the database refuses, e.g. because the schema does not exist yet
     */
    public void replaceAll(final SeedData data) throws SQLException {
        boolean autoCommit = connection.getAutoCommit();
        connection.setAutoCommit(false);
        try {
            try (Statement statement = connection.createStatement()) {
                statement.execute("truncate table " + TABLES);
            }
            writeProducts(data);
            writeOrders(data);
            connection.commit();
        } catch (SQLException | RuntimeException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(autoCommit);
        }
    }

    private void writeProducts(final SeedData data) throws SQLException {
        try (Batch products = new Batch("insert into product (id, name, description, price) values (?, ?, ?, ?)")) {
            for (Product product : data.products()) {
                products.add(product.id(), product.name(), product.description(), product.price());
            }
        }
        try (Batch stock = new Batch("insert into stock (product_id, available) values (?, ?)")) {
            for (Product product : data.products()) {
                stock.add(product.id(), product.stock());
            }
        }
    }

    /** One pass per table, parents before children, so that every foreign key is satisfied. */
    private void writeOrders(final SeedData data) throws SQLException {
        try (Batch orders = new Batch("""
                insert into orders (id, customer_id, idempotency_key, total_price, ship_name, ship_street,
                    ship_postal_code, ship_city, ship_country, status, cancellation_reason, created_at)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""")) {
            for (Order order : data.orders()) {
                Address address = order.address();
                orders.add(order.id(), order.customerId(), order.idempotencyKey(), order.totalPrice(),
                        address.name(), address.street(), address.postalCode(), address.city(), address.country(),
                        order.status().name(),
                        order.cancellationReason() == null ? null : order.cancellationReason().name(),
                        Timestamp.from(order.createdAt()));
            }
        }
        try (Batch lines = new Batch("""
                insert into order_line (order_id, line_no, product_id, quantity, unit_price) values (?, ?, ?, ?, ?)""")) {
            for (Order order : data.orders()) {
                for (int lineNo = 0; lineNo < order.lines().size(); lineNo++) {
                    Line line = order.lines().get(lineNo);
                    lines.add(order.id(), lineNo, line.productId(), line.quantity(), line.unitPrice());
                }
            }
        }

        // what the checkout leaves behind: out of stock → nothing; declined → released reservation and
        // declined payment; confirmed → reservation, authorised payment and shipment
        List<Order> reserved = data.orders().stream()
                .filter(order -> order.cancellationReason() != CancellationReason.OUT_OF_STOCK)
                .toList();
        try (Batch reservations = new Batch("insert into reservation (order_id, status) values (?, ?)")) {
            for (Order order : reserved) {
                reservations.add(order.id(), isConfirmed(order) ? "RESERVED" : "RELEASED");
            }
        }
        try (Batch items = new Batch("""
                insert into reservation_item (order_id, line_no, product_id, quantity) values (?, ?, ?, ?)""")) {
            for (Order order : reserved) {
                for (int lineNo = 0; lineNo < order.lines().size(); lineNo++) {
                    Line line = order.lines().get(lineNo);
                    items.add(order.id(), lineNo, line.productId(), line.quantity());
                }
            }
        }
        try (Batch payments = new Batch("""
                insert into payment (id, order_id, amount, status, created_at) values (?, ?, ?, ?, ?)""")) {
            for (Order order : reserved) {
                payments.add(SeedGenerator.id("payment-" + order.id()), order.id(), order.totalPrice(),
                        isConfirmed(order) ? "AUTHORIZED" : "DECLINED", Timestamp.from(order.createdAt()));
            }
        }
        try (Batch shipments = new Batch("""
                insert into shipment (id, order_id, ship_name, ship_street, ship_postal_code, ship_city,
                    ship_country, status, created_at)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?)""")) {
            for (Order order : reserved) {
                if (isConfirmed(order)) {
                    Address address = order.address();
                    shipments.add(SeedGenerator.id("shipment-" + order.id()), order.id(), address.name(),
                            address.street(), address.postalCode(), address.city(), address.country(), "CREATED",
                            Timestamp.from(order.createdAt().plusSeconds(1)));
                }
            }
        }
    }

    private static boolean isConfirmed(final Order order) {
        return order.status() == Status.CONFIRMED;
    }

    /** A prepared statement that is sent in batches; {@link #close()} sends the rest. */
    private final class Batch implements AutoCloseable {
        private final PreparedStatement statement;
        private int pending;

        Batch(final String sql) throws SQLException {
            this.statement = connection.prepareStatement(sql);
        }

        void add(final Object... values) throws SQLException {
            for (int i = 0; i < values.length; i++) {
                if (values[i] == null) {
                    statement.setNull(i + 1, Types.VARCHAR);
                } else {
                    statement.setObject(i + 1, values[i]);
                }
            }
            statement.addBatch();
            if (++pending == BATCH_SIZE) {
                statement.executeBatch();
                pending = 0;
            }
        }

        @Override
        public void close() throws SQLException {
            try (statement) {
                if (pending > 0) {
                    statement.executeBatch();
                }
            }
        }
    }
}
