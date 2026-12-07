package com.lowtide.client.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/**
 * Stores a key code as an int. {@link #NONE} means unbound.
 * Key codes are whatever the game's input layer reports; the value is not interpreted here.
 */
public final class KeybindSetting extends Setting<Integer> {
    public static final int NONE = -1;

    public KeybindSetting(String name, String description, int defaultKey) {
        super(name, description, defaultKey);
    }

    @Override
    protected Integer coerce(Integer raw) {
        return raw == null || raw < 0 ? NONE : raw;
    }

    public int key() {
        return value;
    }

    public boolean isBound() {
        return value != NONE;
    }

    @Override
    public JsonElement toJson() {
        return new JsonPrimitive(value);
    }

    @Override
    public void fromJson(JsonElement element) {
        if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
            set(element.getAsInt());
        }
    }
}
