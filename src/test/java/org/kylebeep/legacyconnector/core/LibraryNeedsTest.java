package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** A mod that lacks a library, with or without that library's build for 1.21.1 beside it (#730). */
class LibraryNeedsTest {
    private static final Throwable GONE = new RuntimeException(new NoClassDefFoundError("software.bernie.geckolib3.GeckoLib"));

    private static String need(Throwable t, Set<String> legacy, Set<String> modern) {
        return LibraryNeeds.sentence(t, "1.12.2", legacy::contains, modern::contains);
    }

    @Test
    void theModernBuildDoesNotCount() {
        assertEquals("needs GeckoLib 3 for Minecraft 1.12.2; the 1.21.1 build does not replace it", need(GONE, Set.of(), Set.of("geckolib")));
        assertEquals("needs GeckoLib 3 for Minecraft 1.12.2, which is not installed", need(GONE, Set.of(), Set.of()));
        assertEquals("needs LLibrary for Minecraft 1.12.2, which is not installed", need(new NoClassDefFoundError("net/ilexiconn/llibrary/server/X"), Set.of(), Set.of("-")));
    }

    @Test
    void otherFailuresAreNotJudged() {
        assertNull(need(GONE, Set.of("geckolib3"), Set.of("geckolib")));
        assertNull(need(new NoClassDefFoundError("some/other/Thing"), Set.of(), Set.of()));
        assertNull(need(new NoClassDefFoundError("Could not initialize class software.bernie.geckolib3.GeckoLib"), Set.of(), Set.of()));
        assertNull(need(new NoSuchMethodError("'void software.bernie.geckolib3.GeckoLib.initialize()'"), Set.of(), Set.of()));
    }

    @Test
    void theMessageOfTheFailedModSaysIt() {
        var meta = new JsonObject();
        meta.addProperty("modernId", "da");
        meta.addProperty("sourceVersion", "1.11.2");
        var mod = new LegacyModRecord("1.12.2", "da", "example.Main", null, null, meta);
        var e = new LegacyModException(mod, "preInit", GONE, null, LibraryNeeds.sentence(GONE, mod.minecraftVersion(), id -> false, id -> true));
        assertTrue(e.getMessage().endsWith("failed during preInit: needs GeckoLib 3 for Minecraft 1.11.2; the 1.21.1 build does not replace it"
                + " (missing class software.bernie.geckolib3.GeckoLib)"), e.getMessage());
        assertNull(new LegacyModException(mod, "preInit", new IllegalStateException("x"), null, null).library());
    }
}
