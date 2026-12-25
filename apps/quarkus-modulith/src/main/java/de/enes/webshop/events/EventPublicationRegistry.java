package de.enes.webshop.events;

import io.quarkus.arc.All;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.runtime.StartupEvent;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Singleton;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Status;
import jakarta.transaction.Synchronization;
import jakarta.transaction.Transactional;
import jakarta.transaction.TransactionSynchronizationRegistry;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.jboss.logging.Logger;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

/**
 * Event Publication Registry: the counterpart of what Spring Modulith provides to the Spring variant,
 * with the same behaviour and the same table ({@code event_publication}).
 *
 * <ol>
 *   <li>{@link #publish} stores one row per matching listener in the publishing transaction, so an
 *       event exists exactly if the business change was committed.</li>
 *   <li>After the commit, each listener runs asynchronously in its own transaction; the row is
 *       deleted in that transaction (Spring: {@code completion-mode: delete}).</li>
 *   <li>Rows still present at startup are delivered again
 *       (Spring: {@code republish-outstanding-events-on-restart}).</li>
 * </ol>
 *
 * <p>The listeners run on {@value #THREADS} threads, like Spring Boot's default task executor.
 */
@Singleton
public class EventPublicationRegistry {

    private static final Logger LOG = Logger.getLogger(EventPublicationRegistry.class);
    static final int THREADS = 8;

    private final EntityManager entityManager;
    private final ObjectMapper json;
    private final TransactionSynchronizationRegistry transactions;
    private final List<ModuleListener<?>> listeners;
    private final ExecutorService executor =
            Executors.newFixedThreadPool(THREADS, Thread.ofPlatform().name("event-", 1).factory());

    EventPublicationRegistry(final EntityManager entityManager, final ObjectMapper json,
                             final TransactionSynchronizationRegistry transactions,
                             @All final List<ModuleListener<?>> listeners) {
        this.entityManager = entityManager;
        this.json = json;
        this.transactions = transactions;
        this.listeners = List.copyOf(listeners);
    }

    /**
     * Stores the event for every listener of its type and delivers it after the commit.
     *
     * @param event the event
     * @throws jakarta.transaction.TransactionalException if no transaction is active: without one
     *                                                     the event could get lost
     */
    @Transactional(Transactional.TxType.MANDATORY)
    public void publish(final Object event) {
        String serialized = serialize(event);
        for (ModuleListener<?> listener : listeners) {
            if (listener.eventType().isInstance(event)) {
                UUID id = UUID.randomUUID();
                entityManager.persist(new EventPublicationEntity(id, listener.id(), event.getClass().getName(),
                        serialized, Instant.now()));
                transactions.registerInterposedSynchronization(new Synchronization() {
                    @Override
                    public void beforeCompletion() {
                        // nothing to do before the commit
                    }

                    @Override
                    public void afterCompletion(final int status) {
                        if (status == Status.STATUS_COMMITTED) {
                            executor.execute(() -> deliver(id, listener, event));
                        }
                    }
                });
            }
        }
    }

    /** Delivers the publications that were not completed before the last shutdown or crash. */
    void republishOutstanding(@Observes final StartupEvent start) {
        List<EventPublicationEntity> outstanding = QuarkusTransaction.requiringNew().call(() ->
                entityManager.createQuery("select p from EventPublicationEntity p order by p.publicationDate",
                        EventPublicationEntity.class).getResultList());
        if (!outstanding.isEmpty()) {
            LOG.infof("Republishing %d outstanding event publications", outstanding.size());
        }
        for (EventPublicationEntity publication : outstanding) {
            Optional<ModuleListener<?>> listener = listeners.stream()
                    .filter(candidate -> candidate.id().equals(publication.listenerId()))
                    .findFirst();
            if (listener.isEmpty()) {
                LOG.warnf("No listener %s for event publication %s", publication.listenerId(), publication.id());
                continue;
            }
            Object event = deserialize(publication);
            executor.execute(() -> deliver(publication.id(), listener.get(), event));
        }
    }

    @PreDestroy
    void stop() throws InterruptedException {
        executor.shutdown();
        executor.awaitTermination(10, TimeUnit.SECONDS);
    }

    private <T> void deliver(final UUID id, final ModuleListener<T> listener, final Object event) {
        try {
            QuarkusTransaction.requiringNew().run(() -> {
                listener.on(listener.eventType().cast(event));
                entityManager.createQuery("delete from EventPublicationEntity p where p.id = :id")
                        .setParameter("id", id)
                        .executeUpdate();
            });
        } catch (RuntimeException e) {
            LOG.errorf(e, "Listener %s failed for event publication %s; it is sent again after a restart",
                    listener.id(), id);
        }
    }

    private String serialize(final Object event) {
        try {
            return json.writeValueAsString(event);
        } catch (JacksonException e) {
            throw new IllegalArgumentException("Cannot serialize " + event.getClass().getName(), e);
        }
    }

    private Object deserialize(final EventPublicationEntity publication) {
        try {
            return json.readValue(publication.serializedEvent(), Class.forName(publication.eventType()));
        } catch (JacksonException | ClassNotFoundException e) {
            throw new IllegalStateException("Cannot read event publication " + publication.id(), e);
        }
    }
}
