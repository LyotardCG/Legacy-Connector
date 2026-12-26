package org.kylebeep.legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/**
 * NeoForge 21.1 builds before 21.1.263 have no {@code EnchantedEntityLootEvent} (issue 479): only the listener class may name it, so the layer's
 * other 1.20.1 event listeners load and register on such a build.
 */
class LootingListener1201Test {
    private static final String EVENT = "net/neoforged/neoforge/event/enchanting/EnchantedEntityLootEvent";

    private static boolean names(Class<?> c) throws Exception {
        try (InputStream in = c.getResourceAsStream(c.getName().substring(c.getName().lastIndexOf('.') + 1) + ".class")) {
            return new String(in.readAllBytes(), StandardCharsets.ISO_8859_1).contains(EVENT);
        }
    }

    @Test
    void onlyTheListenerNamesTheEvent() throws Exception {
        assertFalse(names(Forge1201Events.class), "Forge1201Events must not name the event");
        assertFalse(names(Forge1201Events.Looting.class), "the guard must not name the event");
        assertFalse(names(LootingLevels1201.class), "the hooks of older builds must not name the event");
        assertTrue(names(Forge1201Events.Looting.Listener.class));
    }

    @Test
    void theGuardAsksWithoutLoading() {
        assertTrue(Forge1201Events.Looting.available(Forge1201Events.Looting.EVENT), "this build (21.1.268) has the event");
        assertFalse(Forge1201Events.Looting.available("net.neoforged.neoforge.event.enchanting.NoSuchEvent"));
    }
}
