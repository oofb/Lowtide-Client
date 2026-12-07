package com.lowtide.client.module;

import com.lowtide.client.event.Event;
import com.lowtide.client.event.EventBus;
import com.lowtide.client.setting.BooleanSetting;
import com.lowtide.client.setting.KeybindSetting;
import com.lowtide.client.setting.Setting;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Base class for every feature. Event listeners registered with {@link #listen} are only attached
 * while the module is enabled, so a disabled module costs nothing per tick.
 */
public abstract class Module {
    private static final Logger LOGGER = LoggerFactory.getLogger("LowTide/Module");

    private final String name;
    private final String description;
    private final Category category;
    private final List<Setting<?>> settings = new ArrayList<>();
    private final List<PendingListener<?>> pendingListeners = new ArrayList<>();
    private final List<Runnable> activeSubscriptions = new ArrayList<>();

    private final KeybindSetting keybind = new KeybindSetting("Keybind", "Key that toggles this module", KeybindSetting.NONE);
    private final BooleanSetting showInList = new BooleanSetting("Show in ArrayList", "Show this module in the HUD ArrayList", true);

    private EventBus bus;
    private boolean enabled;
    private boolean startupEnabled;

    protected Module(String name, String description, Category category) {
        this.name = Objects.requireNonNull(name);
        this.description = description == null ? "" : description;
        this.category = Objects.requireNonNull(category);
    }

    // ---- identity -------------------------------------------------------------------------

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public Category getCategory() {
        return category;
    }

    // ---- settings -------------------------------------------------------------------------

    protected <S extends Setting<?>> S addSetting(S setting) {
        for (Setting<?> existing : settings) {
            if (existing.getName().equalsIgnoreCase(setting.getName())) {
                throw new IllegalArgumentException("Duplicate setting '" + setting.getName() + "' in module " + name);
            }
        }
        settings.add(setting);
        return setting;
    }

    public List<Setting<?>> getSettings() {
        return Collections.unmodifiableList(settings);
    }

    public KeybindSetting getKeybind() {
        return keybind;
    }

    public BooleanSetting getShowInList() {
        return showInList;
    }

    // ---- state ----------------------------------------------------------------------------

    public boolean isEnabled() {
        return enabled;
    }

    public void toggle() {
        setEnabled(!enabled);
    }

    /** Enabled state read from the config file; applied by {@link ModuleManager#restoreEnabledStates()}. */
    boolean isStartupEnabled() {
        return startupEnabled;
    }

    public void setStartupEnabled(boolean value) {
        this.startupEnabled = value;
    }

    void attach(EventBus bus) {
        this.bus = bus;
    }

    public void setEnabled(boolean value) {
        if (value == enabled) {
            return;
        }
        if (value) {
            enable();
        } else {
            disable();
        }
    }

    private void enable() {
        if (bus == null) {
            LOGGER.error("Module {} cannot be enabled before it is registered", name);
            return;
        }
        try {
            subscribeAll();
            onEnable();
            enabled = true;
        } catch (Exception | LinkageError e) {
            LOGGER.error("Module {} failed to enable and was turned off", name, e);
            unsubscribeAll();
            enabled = false;
        }
    }

    private void disable() {
        enabled = false;
        unsubscribeAll();
        try {
            onDisable();
        } catch (Exception | LinkageError e) {
            LOGGER.error("Module {} threw while disabling", name, e);
        }
    }

    // ---- events ---------------------------------------------------------------------------

    /** Registers a listener that is active only while this module is enabled. Call from the constructor. */
    protected <T extends Event> void listen(Class<T> type, Consumer<T> listener) {
        PendingListener<T> pending = new PendingListener<>(type, listener);
        pendingListeners.add(pending);
        if (enabled && bus != null) {
            activeSubscriptions.add(pending.subscribe(bus));
        }
    }

    private void subscribeAll() {
        unsubscribeAll();
        for (PendingListener<?> p : pendingListeners) {
            activeSubscriptions.add(p.subscribe(bus));
        }
    }

    private void unsubscribeAll() {
        for (Runnable r : activeSubscriptions) {
            r.run();
        }
        activeSubscriptions.clear();
    }

    private record PendingListener<T extends Event>(Class<T> type, Consumer<T> listener) {
        Runnable subscribe(EventBus bus) {
            return bus.subscribe(type, listener);
        }
    }

    // ---- hooks ----------------------------------------------------------------------------

    protected void onEnable() {
    }

    protected void onDisable() {
    }

    /** Optional short text shown after the name in the ArrayList (for example the current mode). */
    public String getSuffix() {
        return "";
    }
}
