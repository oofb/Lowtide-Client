package com.lowtide.client;

import com.lowtide.client.config.ConfigManager;
import com.lowtide.client.event.EventBus;
import com.lowtide.client.event.TickEvent;
import com.lowtide.client.module.ModuleManager;
import com.lowtide.client.module.ModuleRegistry;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class LowTideClient implements ClientModInitializer {
    public static final String NAME = "LowTide";
    public static final Logger LOGGER = LoggerFactory.getLogger(NAME);

    private static EventBus events;
    private static ModuleManager modules;
    private static ConfigManager config;
    private static boolean started;

    public static EventBus events() {
        return events;
    }

    public static ModuleManager modules() {
        return modules;
    }

    public static ConfigManager config() {
        return config;
    }

    @Override
    public void onInitializeClient() {
        try {
            events = new EventBus();
            modules = new ModuleManager(events);
            ModuleRegistry.registerAll(modules);

            config = new ConfigManager(FabricLoader.getInstance().getConfigDir().resolve("lowtide"), modules);
            config.load();

            ClientTickEvents.END_CLIENT_TICK.register(client -> {
                if (!started) {
                    started = true;
                    modules.restoreEnabledStates();
                }
                events.post(TickEvent.INSTANCE);
            });
            ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
                config.save(); // save first: disabling modules would otherwise be written as "off"
                modules.disableAll();
            });

            LOGGER.info("LowTide Client initialised with {} modules", modules.getModules().size());
        } catch (Exception e) {
            LOGGER.error("LowTide Client failed to initialise", e);
        }
    }
}
