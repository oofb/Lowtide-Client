package com.lowtide.client.module;

/**
 * Central place where modules are registered. Phase 1 ships the module framework only;
 * each later phase adds its real modules here (Combat, Visuals, Movement).
 */
public final class ModuleRegistry {
    private ModuleRegistry() {
    }

    public static void registerAll(ModuleManager manager) {
        // Intentionally empty in Phase 1. No placeholder modules are registered.
    }
}
