package com.lowtide.client;

import com.google.gson.JsonPrimitive;
import com.lowtide.client.config.ConfigManager;
import com.lowtide.client.event.EventBus;
import com.lowtide.client.event.TickEvent;
import com.lowtide.client.module.Category;
import com.lowtide.client.module.Module;
import com.lowtide.client.module.ModuleManager;
import com.lowtide.client.setting.BooleanSetting;
import com.lowtide.client.setting.ColorSetting;
import com.lowtide.client.setting.ModeSetting;
import com.lowtide.client.setting.NumberSetting;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class CoreTest {
    static final class TestModule extends Module {
        int ticks;
        boolean failOnEnable;
        final BooleanSetting flag = addSetting(new BooleanSetting("Flag", "", false));
        final NumberSetting range = addSetting(new NumberSetting("Range", "", 3.0, 1.0, 6.0, 0.1));
        final ModeSetting mode = addSetting(new ModeSetting("Mode", "", "A", "A", "B", "C"));
        final ColorSetting color = addSetting(new ColorSetting("Color", "", 0xFF22D3EE));

        TestModule(String name) {
            super(name, "test module " + name, Category.COMBAT);
            listen(TickEvent.class, e -> ticks++);
        }

        @Override
        protected void onEnable() {
            if (failOnEnable) {
                throw new IllegalStateException("boom");
            }
        }
    }

    @Test
    void listenersOnlyRunWhileEnabled() {
        EventBus bus = new EventBus();
        ModuleManager mm = new ModuleManager(bus);
        TestModule m = new TestModule("Test");
        mm.register(m);

        bus.post(TickEvent.INSTANCE);
        assertEquals(0, m.ticks);
        assertEquals(0, bus.listenerCount(TickEvent.class));

        m.setEnabled(true);
        bus.post(TickEvent.INSTANCE);
        assertEquals(1, m.ticks);

        m.setEnabled(false);
        bus.post(TickEvent.INSTANCE);
        assertEquals(1, m.ticks);
        assertEquals(0, bus.listenerCount(TickEvent.class));
    }

    @Test
    void failingEnableLeavesModuleOffAndUnsubscribed() {
        EventBus bus = new EventBus();
        ModuleManager mm = new ModuleManager(bus);
        TestModule m = new TestModule("Test");
        m.failOnEnable = true;
        mm.register(m);
        m.setEnabled(true);
        assertFalse(m.isEnabled());
        assertEquals(0, bus.listenerCount(TickEvent.class));
    }

    @Test
    void throwingListenerDoesNotBreakOthers() {
        EventBus bus = new EventBus();
        int[] hits = {0};
        bus.subscribe(TickEvent.class, e -> {
            throw new RuntimeException("bad listener");
        });
        bus.subscribe(TickEvent.class, e -> hits[0]++);
        bus.post(TickEvent.INSTANCE);
        assertEquals(1, hits[0]);
    }

    @Test
    void settingsClampSnapAndValidate() {
        TestModule m = new TestModule("Test");
        m.range.set(99.0);
        assertEquals(6.0, m.range.get());
        m.range.set(2.04);
        assertEquals(2.0, m.range.get());
        m.range.set(Double.NaN);
        assertEquals(1.0, m.range.get());
        m.mode.set("Nope");
        assertEquals("A", m.mode.get());
        m.mode.cycle();
        assertEquals("B", m.mode.get());
        m.mode.fromJson(new JsonPrimitive("C"));
        assertEquals("C", m.mode.get());
        m.flag.fromJson(new JsonPrimitive("not a bool"));
        assertFalse(m.flag.get());
    }

    @Test
    void duplicateModuleOrSettingNamesRejected() {
        ModuleManager mm = new ModuleManager(new EventBus());
        mm.register(new TestModule("Same"));
        assertThrows(IllegalArgumentException.class, () -> mm.register(new TestModule("same")));
    }

    @Test
    void searchFindsByNameAndDescription() {
        ModuleManager mm = new ModuleManager(new EventBus());
        mm.register(new TestModule("Alpha"));
        mm.register(new TestModule("Beta"));
        assertEquals(1, mm.search("alp").size());
        assertEquals(2, mm.search("test module").size());
        assertEquals(2, mm.search("").size());
    }

    @Test
    void configRoundTrips(@TempDir Path dir) {
        EventBus bus = new EventBus();
        ModuleManager mm = new ModuleManager(bus);
        TestModule m = new TestModule("Test");
        mm.register(m);
        m.setEnabled(true);
        m.flag.set(true);
        m.range.set(4.5);
        m.mode.set("C");
        m.color.set(0x80112233);
        m.getKeybind().set(42);
        new ConfigManager(dir, mm).save();

        ModuleManager mm2 = new ModuleManager(new EventBus());
        TestModule m2 = new TestModule("Test");
        mm2.register(m2);
        new ConfigManager(dir, mm2).load();
        assertTrue(m2.flag.get());
        assertEquals(4.5, m2.range.get());
        assertEquals("C", m2.mode.get());
        assertEquals(0x80112233, m2.color.get());
        assertEquals(42, m2.getKeybind().key());
        assertFalse(m2.isEnabled());
        mm2.restoreEnabledStates();
        assertTrue(m2.isEnabled());
    }

    @Test
    void corruptConfigIsQuarantinedNotFatal(@TempDir Path dir) throws Exception {
        Files.writeString(dir.resolve("config.json"), "{ this is not json");
        ModuleManager mm = new ModuleManager(new EventBus());
        mm.register(new TestModule("Test"));
        ConfigManager cm = new ConfigManager(dir, mm);
        assertDoesNotThrow(cm::load);
        assertTrue(Files.exists(dir.resolve("config.json.corrupt")));
        assertFalse(Files.exists(dir.resolve("config.json")));
    }

    @Test
    void wrongTypesInConfigKeepDefaults(@TempDir Path dir) throws Exception {
        Files.writeString(dir.resolve("config.json"),
                "{\"modules\":{\"Test\":{\"enabled\":\"yes\",\"settings\":{\"Range\":\"x\",\"Flag\":5,\"Mode\":\"Z\"}}}}");
        ModuleManager mm = new ModuleManager(new EventBus());
        TestModule m = new TestModule("Test");
        mm.register(m);
        new ConfigManager(dir, mm).load();
        assertEquals(3.0, m.range.get());
        assertFalse(m.flag.get());
        assertEquals("A", m.mode.get());
    }
}
