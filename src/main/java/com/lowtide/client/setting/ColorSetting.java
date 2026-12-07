package com.lowtide.client.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** A color stored as ARGB; persisted as a hex string such as "#FF22D3EE". */
public final class ColorSetting extends Setting<Integer> {
    public ColorSetting(String name, String description, int argb) {
        super(name, description, argb);
    }

    @Override
    protected Integer coerce(Integer raw) {
        return raw == null ? getDefault() : raw;
    }

    public int argb() {
        return value;
    }

    @Override
    public JsonElement toJson() {
        return new JsonPrimitive(String.format("#%08X", value));
    }

    @Override
    public void fromJson(JsonElement element) {
        if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
            return;
        }
        String s = element.getAsString().trim();
        if (s.startsWith("#")) {
            s = s.substring(1);
        }
        try {
            if (s.length() == 6) {
                set((int) (0xFF000000L | Long.parseLong(s, 16)));
            } else if (s.length() == 8) {
                set((int) Long.parseLong(s, 16));
            }
        } catch (NumberFormatException ignored) {
            // Keep the current value on malformed input.
        }
    }
}
