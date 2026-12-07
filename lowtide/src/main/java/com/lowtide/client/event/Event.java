package com.lowtide.client.event;

/** Base type for everything posted on the {@link EventBus}. */
public abstract class Event {
    private boolean cancelled;

    /** Whether listeners may cancel this event. Subclasses opt in by overriding. */
    public boolean isCancellable() {
        return false;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public void cancel() {
        if (isCancellable()) {
            cancelled = true;
        }
    }
}
