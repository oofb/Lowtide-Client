package com.lowtide.client.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class NumberSetting extends Setting<Double> {
    private final double min;
    private final double max;
    private final double step;

    public NumberSetting(String name, String description, double defaultValue, double min, double max, double step) {
        super(name, description, clamp(defaultValue, min, max));
        if (min > max) {
            throw new IllegalArgumentException("min > max for setting " + name);
        }
        this.min = min;
        this.max = max;
        this.step = step;
    }

    private static double clamp(double v, double min, double max) {
        if (Double.isNaN(v)) {
            return min;
        }
        return Math.max(min, Math.min(max, v));
    }

    @Override
    protected Double coerce(Double raw) {
        double v = raw == null ? getDefault() : raw;
        if (step > 0) {
            v = min + Math.round((v - min) / step) * step;
            // Avoid floating point noise such as 0.30000000000000004.
            v = Math.round(v * 1.0E6) / 1.0E6;
        }
        return clamp(v, min, max);
    }

    public double getMin() {
        return min;
    }

    public double getMax() {
        return max;
    }

    public double getStep() {
        return step;
    }

    public double doubleValue() {
        return value;
    }

    public float floatValue() {
        return value.floatValue();
    }

    public int intValue() {
        return (int) Math.round(value);
    }

    @Override
    public JsonElement toJson() {
        return new JsonPrimitive(value);
    }

    @Override
    public void fromJson(JsonElement element) {
        if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
            set(element.getAsDouble());
        }
    }
}
