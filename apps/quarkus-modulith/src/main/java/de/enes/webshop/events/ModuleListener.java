package de.enes.webshop.events;

/**
 * Listener of a module for events of another module; the counterpart of Spring Modulith's
 * {@code @ApplicationModuleListener}. It runs asynchronously in its own transaction after the
 * publishing transaction has committed (see {@link EventPublicationRegistry}).
 *
 * @param <T> the type of event
 */
public interface ModuleListener<T> {

    /**
     * Identifies the listener in the table {@code event_publication}. Must not change between
     * releases, otherwise stored publications are not delivered after a restart.
     *
     * @return the id, in the format of Spring Modulith ({@code Class.method(EventType)})
     */
    String id();

    /**
     * @return the type of event the listener handles
     */
    Class<T> eventType();

    /**
     * Handles the event. Throwing an exception leaves the publication incomplete; it is sent again
     * after the next restart.
     *
     * @param event the event
     */
    void on(T event);
}
