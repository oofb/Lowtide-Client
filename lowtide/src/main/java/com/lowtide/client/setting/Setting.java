package com.lowtide.client.setting;

import com.google.gson.JsonElement;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** A named, persistable module option. */
public abstract class Setting<T> {
    private final String name;
    private final String description;
    private final T defaultValue;
    private final List<Consumer<T>> changeListeners = new ArrayList<>(1);
    private BooleanSupplier visibility = () -> true;
    protected T value;

    protected Setting(String name, String description, T defaultValue) {
        this.name = Objects.requireNonNull(name);
        this.description = description == null ? "" : description;
        this.defaultValue = defaultValue;
        this.value = defaultValue;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public T get() {
        return value;
    }

    public T getDefault() {
        return defaultValue;
    }

    /** Sets the value (after {@link #coerce}); notifies listeners only when the value actually changes. */
    public void set(T newValue) {
        T coerced = coerce(newValue);
        if (Objects.equals(coerced, value)) {
            return;
        }
        value = coerced;
        for (Consumer<T> l : changeListeners) {
            l.accept(coerced);
        }
    }

    public void reset() {
        set(defaultValue);
    }

    /** Validates or clamps an incoming value. */
    protected abstract T coerce(T raw);

    public abstract JsonElement toJson();

    /** Loads from JSON. Must tolerate wrong types by leaving the value unchanged. */
    public abstract void fromJson(JsonElement element);

    public Setting<T> onChange(Consumer<T> listener) {
        changeListeners.add(listener);
        return this;
    }

    /** Lets a setting hide itself in the GUI depending on other settings. */
    public Setting<T> visibleWhen(BooleanSupplier condition) {
        this.visibility = condition;
        return this;
    }

    public boolean isVisible() {
        return visibility.getAsBoolean();
    }
}
