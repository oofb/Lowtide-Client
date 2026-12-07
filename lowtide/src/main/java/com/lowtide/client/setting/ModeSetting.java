package com.lowtide.client.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

import java.util.List;

public final class ModeSetting extends Setting<String> {
    private final List<String> modes;

    public ModeSetting(String name, String description, String defaultValue, String... modes) {
        super(name, description, defaultValue);
        if (modes.length == 0 || !List.of(modes).contains(defaultValue)) {
            throw new IllegalArgumentException("Default mode must be one of the modes for setting " + name);
        }
        this.modes = List.of(modes);
    }

    @Override
    protected String coerce(String raw) {
        return raw != null && modes.contains(raw) ? raw : value;
    }

    public List<String> getModes() {
        return modes;
    }

    public boolean is(String mode) {
        return value.equals(mode);
    }

    public int index() {
        return modes.indexOf(value);
    }

    public void cycle() {
        set(modes.get((index() + 1) % modes.size()));
    }

    @Override
    public JsonElement toJson() {
        return new JsonPrimitive(value);
    }

    @Override
    public void fromJson(JsonElement element) {
        if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
            set(element.getAsString());
        }
    }
}
