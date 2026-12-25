package de.enes.webshop.events;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * A stored event publication (table {@code event_publication}, the schema of Spring Modulith's
 * Event Publication Registry). One row per event and listener, deleted once the listener completed it.
 */
@Entity
@Table(name = "event_publication")
class EventPublicationEntity {

    @Id
    private UUID id;

    @Column(name = "listener_id", nullable = false, columnDefinition = "text")
    private String listenerId;

    @Column(name = "event_type", nullable = false, columnDefinition = "text")
    private String eventType;

    @Column(name = "serialized_event", nullable = false, columnDefinition = "text")
    private String serializedEvent;

    @Column(name = "publication_date", nullable = false)
    private Instant publicationDate;

    protected EventPublicationEntity() {
        // for JPA
    }

    EventPublicationEntity(final UUID id, final String listenerId, final String eventType,
                           final String serializedEvent, final Instant publicationDate) {
        this.id = id;
        this.listenerId = listenerId;
        this.eventType = eventType;
        this.serializedEvent = serializedEvent;
        this.publicationDate = publicationDate;
    }

    UUID id() {
        return id;
    }

    String listenerId() {
        return listenerId;
    }

    String eventType() {
        return eventType;
    }

    String serializedEvent() {
        return serializedEvent;
    }
}
