package de.enes.webshop.events;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

import de.enes.webshop.TestData;
import de.enes.webshop.order.model.OrderConfirmed;
import de.enes.webshop.order.model.ShippingAddress;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.TransactionalException;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

/**
 * The guarantees the Spring variant gets from Spring Modulith's Event Publication Registry.
 */
@QuarkusTest
class EventPublicationRegistryTest {

    private static final String LISTENER =
            "de.enes.webshop.transport.listener.OrderConfirmedListener.on(de.enes.webshop.order.model.OrderConfirmed)";

    @Inject
    EventPublicationRegistry registry;

    @Inject
    EntityManager entityManager;

    @Inject
    ObjectMapper json;

    @Inject
    DataSource dataSource;

    @BeforeEach
    void loadTestData() {
        TestData.load(dataSource);
    }

    @Test
    void publishingWithoutTransactionFails() {
        assertThatThrownBy(() -> registry.publish(event(UUID.randomUUID())))
                .isInstanceOf(TransactionalException.class);
    }

    @Test
    void rolledBackTransactionPublishesNothing() throws InterruptedException {
        UUID orderId = UUID.randomUUID();

        assertThatThrownBy(() -> QuarkusTransaction.requiringNew().run(() -> {
            registry.publish(event(orderId));
            QuarkusTransaction.setRollbackOnly();
        })).hasRootCauseMessage("setRollbackOnly called from:");
        Thread.sleep(500);   // a delivery would run asynchronously

        assertThat(publications()).isZero();
        assertThat(shipments(orderId)).isZero();
    }

    @Test
    void outstandingPublicationIsDeliveredAgainAfterRestart() throws Exception {
        // as left behind by a crash between commit and listener
        UUID orderId = UUID.randomUUID();
        OrderConfirmed event = event(orderId);
        QuarkusTransaction.requiringNew().run(() -> entityManager.persist(new EventPublicationEntity(
                UUID.randomUUID(), LISTENER, OrderConfirmed.class.getName(), json.writeValueAsString(event),
                Instant.now())));

        registry.republishOutstanding(null);

        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> {
            assertThat(shipments(orderId)).isOne();
            assertThat(publications()).isZero();
        });
    }

    private long publications() {
        return QuarkusTransaction.requiringNew().call(() ->
                entityManager.createQuery("select count(p) from EventPublicationEntity p", Long.class)
                        .getSingleResult());
    }

    private long shipments(final UUID orderId) {
        return QuarkusTransaction.requiringNew().call(() ->
                ((Number) entityManager.createNativeQuery("select count(*) from shipment where order_id = ?1")
                        .setParameter(1, orderId).getSingleResult()).longValue());
    }

    private static OrderConfirmed event(final UUID orderId) {
        return new OrderConfirmed(orderId, "c1",
                new ShippingAddress("Erika Mustermann", "Lothstraße 64", "80335", "München", "DE"), Instant.now());
    }
}
