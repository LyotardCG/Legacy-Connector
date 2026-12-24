package org.kylepitcock.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.google.gson.JsonObject;
import java.lang.reflect.Field;
import legacyconnector.v1_7_10.cpw.mods.fml.common.LoadController;
import legacyconnector.v1_7_10.cpw.mods.fml.common.Loader;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * A 1.12.2 add-on's preInit that starts the API class of a hosted 1.7.10 mod (1.7.10 Botania's BotaniaAPI registering its flowers in its
 * static initializer, which asks for the active mod): Forge answered the mod that ran the code, so 1.7.10's Loader answers that add-on
 * instead of null (a null made the static initializer fail, and the API class with it for every mod).
 */
class OtherVersionActiveModTest {
    @TempDir
    static java.nio.file.Path gameDir;

    @BeforeAll
    static void paths() {
        if (net.neoforged.fml.loading.FMLPaths.GAMEDIR.get() == null) net.neoforged.fml.loading.FMLPaths.loadAbsolutePaths(gameDir);
    }

    private static void running(LegacyModRecord mod) throws Exception {
        Field f = LegacyLifecycle.class.getDeclaredField("RUNNING");
        f.setAccessible(true);
        f.set(null, mod);
    }

    private static LegacyModRecord mod(String version, String id) {
        var meta = new JsonObject();
        meta.addProperty("modernId", id);
        meta.addProperty("name", "Add-on " + id);
        meta.addProperty("version", "1.9.0");
        return new LegacyModRecord(version, id, "example.Main", null, null, meta);
    }

    @AfterEach
    void clear() throws Exception {
        running(null);
        LoadController.mcc$setActive(null);
    }

    @Test
    void aModOfAnotherVersionInItsLifecycleStepIsTheActiveMod() throws Exception {
        LoadController.mcc$setActive(null);
        var addon = mod("1.12.2", "botania_tweaks");
        running(addon);
        var active = Loader.instance().activeModContainer();
        assertEquals("botania_tweaks", active.getModId());
        assertEquals("Add-on botania_tweaks", active.getName());
        assertEquals("1.9.0", active.getVersion());
        assertSame(active, Loader.instance().activeModContainer());
    }

    @Test
    void noModOrA1710ModWithoutAContainerIsNoActiveMod() throws Exception {
        LoadController.mcc$setActive(null);
        assertNull(Loader.instance().activeModContainer());
        running(mod("1.7.10", "plain"));
        assertNull(Loader.instance().activeModContainer());
        running(mod("1.6.4", "older"));
        assertNull(Loader.instance().activeModContainer());
    }

    @Test
    void anActive1710ModAlwaysWinsAndNothingIsAttributedAfterTheStep() throws Exception {
        // a 1.7.10 mod active (its own registration while a 1.12.2 step is also recorded): the 1.7.10 mod is answered, never the 1.12.2 one
        var own = new org.kylepitcock.legacyconnector.v1_7_10.LegacyModContainer1710(mod("1.7.10", "Botania"));
        running(mod("1.12.2", "botania_tweaks"));
        LoadController.mcc$setActive(own);
        assertSame(own, Loader.instance().activeModContainer());
        // the step ended (LegacyLifecycle clears it in its finally): a later 1.7.10 registration with no mod active is attributed to none
        LoadController.mcc$setActive(null);
        running(null);
        assertNull(Loader.instance().activeModContainer());
    }

    @Test
    void theHandlerAnotherVersionsEventBusRunsIsTheActiveModOnlyWhileItRuns() throws Exception {
        // ExtraBotany registering 1.7.10 Botania's flowers from its own 1.12.2 registry event: no lifecycle step runs, the 1.12.2 bus has its handler
        var addon = mod("1.12.2", "extrabotany");
        var handler = new java.util.concurrent.atomic.AtomicReference<LegacyModRecord>();
        LegacyLifecycle.registerActive("1.12.2", handler::get);
        try {
            LoadController.mcc$setActive(null);
            handler.set(addon);
            assertEquals("extrabotany", Loader.instance().activeModContainer().getModId());
            handler.set(null); // the handler returned: nothing is attributed to it any more
            assertNull(Loader.instance().activeModContainer());
            // a 1.7.10 step runs: its own mod answers (or none), never another version's handler
            handler.set(addon);
            running(mod("1.7.10", "plain"));
            assertNull(Loader.instance().activeModContainer());
        } finally {
            LegacyLifecycle.registerActive("1.12.2", () -> null);
        }
    }
}
