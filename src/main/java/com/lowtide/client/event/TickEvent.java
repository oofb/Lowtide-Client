package com.lowtide.client.event;

/** Posted once at the end of every client tick. A single shared instance is reused to avoid allocations. */
public final class TickEvent extends Event {
    public static final TickEvent INSTANCE = new TickEvent();

    private TickEvent() {
    }
}
