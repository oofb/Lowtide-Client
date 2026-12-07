package com.lowtide.client.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Minimal, allocation-light event bus. Listeners are stored per exact event class.
 * A listener that throws is logged and skipped; it never breaks other listeners or the game.
 */
public final class EventBus {
    private static final Logger LOGGER = LoggerFactory.getLogger("LowTide/Events");

    private final Map<Class<? extends Event>, CopyOnWriteArrayList<Consumer<? extends Event>>> listeners =
            new ConcurrentHashMap<>();

    /**
     * Registers a listener.
     *
     * @return a handle that removes the listener when run
     */
    public <T extends Event> Runnable subscribe(Class<T> type, Consumer<T> listener) {
        CopyOnWriteArrayList<Consumer<? extends Event>> list =
                listeners.computeIfAbsent(type, k -> new CopyOnWriteArrayList<>());
        list.add(listener);
        return () -> list.remove(listener);
    }

    /** Posts an event to all listeners of its exact class and returns it. */
    @SuppressWarnings("unchecked")
    public <T extends Event> T post(T event) {
        List<Consumer<? extends Event>> list = listeners.get(event.getClass());
        if (list == null || list.isEmpty()) {
            return event;
        }
        for (Consumer<? extends Event> raw : list) {
            try {
                ((Consumer<T>) raw).accept(event);
            } catch (Exception | LinkageError e) {
                LOGGER.error("Listener for {} threw an exception", event.getClass().getSimpleName(), e);
            }
        }
        return event;
    }

    public int listenerCount(Class<? extends Event> type) {
        List<Consumer<? extends Event>> list = listeners.get(type);
        return list == null ? 0 : list.size();
    }
}
