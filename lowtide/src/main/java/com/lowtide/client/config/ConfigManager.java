package com.lowtide.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.lowtide.client.module.Module;
import com.lowtide.client.module.ModuleManager;
import com.lowtide.client.setting.Setting;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Saves and loads module state to {@code <config>/lowtide/config.json}.
 * Writes are atomic (temp file then move). A corrupt file is moved aside instead of crashing the game.
 */
public final class ConfigManager {
    public static final int CONFIG_VERSION = 1;
    private static final Logger LOGGER = LoggerFactory.getLogger("LowTide/Config");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Path directory;
    private final Path file;
    private final ModuleManager modules;
    private JsonObject global = new JsonObject();

    public ConfigManager(Path directory, ModuleManager modules) {
        this.directory = directory;
        this.file = directory.resolve("config.json");
        this.modules = modules;
    }

    public Path getFile() {
        return file;
    }

    /** Client-wide values that are not tied to a module (GUI scale, theme, and so on in later phases). */
    public JsonObject global() {
        return global;
    }

    public synchronized void load() {
        if (!Files.exists(file)) {
            LOGGER.info("No config found; using defaults");
            return;
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            JsonElement parsed = JsonParser.parseReader(reader);
            if (!parsed.isJsonObject()) {
                throw new IllegalStateException("Config root is not an object");
            }
            apply(parsed.getAsJsonObject());
            LOGGER.info("Config loaded");
        } catch (Exception e) {
            LOGGER.error("Config could not be read; moving it aside and using defaults", e);
            quarantine();
        }
    }

    private void apply(JsonObject root) {
        if (root.has("global") && root.get("global").isJsonObject()) {
            global = root.getAsJsonObject("global");
        }
        if (!root.has("modules") || !root.get("modules").isJsonObject()) {
            return;
        }
        JsonObject moduleObjects = root.getAsJsonObject("modules");
        for (Module module : modules.getModules()) {
            JsonElement entry = moduleObjects.get(module.getName());
            if (entry == null || !entry.isJsonObject()) {
                continue;
            }
            JsonObject obj = entry.getAsJsonObject();
            try {
                if (obj.has("enabled") && obj.get("enabled").isJsonPrimitive()) {
                    module.setStartupEnabled(obj.get("enabled").getAsBoolean());
                }
                module.getKeybind().fromJson(obj.get("keybind"));
                module.getShowInList().fromJson(obj.get("showInList"));
                JsonObject settingsObj = obj.has("settings") && obj.get("settings").isJsonObject()
                        ? obj.getAsJsonObject("settings") : new JsonObject();
                for (Setting<?> setting : module.getSettings()) {
                    setting.fromJson(settingsObj.get(setting.getName()));
                }
            } catch (Exception e) {
                LOGGER.warn("Skipping unreadable config for module {}", module.getName(), e);
            }
        }
    }

    public synchronized void save() {
        JsonObject root = new JsonObject();
        root.addProperty("configVersion", CONFIG_VERSION);
        root.add("global", global);
        JsonObject moduleObjects = new JsonObject();
        for (Module module : modules.getModules()) {
            JsonObject obj = new JsonObject();
            obj.addProperty("enabled", module.isEnabled());
            obj.add("keybind", module.getKeybind().toJson());
            obj.add("showInList", module.getShowInList().toJson());
            JsonObject settingsObj = new JsonObject();
            for (Setting<?> setting : module.getSettings()) {
                settingsObj.add(setting.getName(), setting.toJson());
            }
            obj.add("settings", settingsObj);
            moduleObjects.add(module.getName(), obj);
        }
        root.add("modules", moduleObjects);

        Path tmp = directory.resolve("config.json.tmp");
        try {
            Files.createDirectories(directory);
            try (Writer writer = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
                GSON.toJson(root, writer);
            }
            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            LOGGER.error("Config could not be saved", e);
        }
    }

    private void quarantine() {
        try {
            Path bad = directory.resolve("config.json.corrupt");
            Files.move(file, bad, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            LOGGER.warn("Could not move the corrupt config aside", ex);
        }
    }
}
