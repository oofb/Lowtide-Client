package com.lowtide.client.module;

import com.lowtide.client.event.EventBus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ModuleManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("LowTide/Modules");

    private final EventBus bus;
    private final Map<String, Module> modules = new LinkedHashMap<>();

    public ModuleManager(EventBus bus) {
        this.bus = bus;
    }

    public void register(Module module) {
        String key = module.getName().toLowerCase(Locale.ROOT);
        if (modules.containsKey(key)) {
            throw new IllegalArgumentException("Duplicate module: " + module.getName());
        }
        module.attach(bus);
        modules.put(key, module);
    }

    public List<Module> getModules() {
        return Collections.unmodifiableList(new ArrayList<>(modules.values()));
    }

    public Module get(String name) {
        return name == null ? null : modules.get(name.toLowerCase(Locale.ROOT));
    }

    public List<Module> getByCategory(Category category) {
        List<Module> result = new ArrayList<>();
        for (Module m : modules.values()) {
            if (m.getCategory() == category) {
                result.add(m);
            }
        }
        return result;
    }

    /** Case-insensitive substring search over names and descriptions; used by the GUI search bar. */
    public List<Module> search(String query) {
        if (query == null || query.isBlank()) {
            return getModules();
        }
        String q = query.trim().toLowerCase(Locale.ROOT);
        List<Module> result = new ArrayList<>();
        for (Module m : modules.values()) {
            if (m.getName().toLowerCase(Locale.ROOT).contains(q)
                    || m.getDescription().toLowerCase(Locale.ROOT).contains(q)) {
                result.add(m);
            }
        }
        return result;
    }

    /** Turns on every module that the loaded config marked as enabled. Call once the game is running. */
    public void restoreEnabledStates() {
        for (Module m : modules.values()) {
            if (m.isStartupEnabled()) {
                m.setEnabled(true);
            }
        }
        LOGGER.info("Restored enabled state for {} modules", modules.size());
    }

    /** Disables everything (used on shutdown). */
    public void disableAll() {
        for (Module m : modules.values()) {
            m.setEnabled(false);
        }
    }
}
