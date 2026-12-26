package org.kylebeep.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Item renderers of 1.16 mods are made before the first resource load; one that cannot be made yet is left for the draw. */
class EarlyIsters1165Test {
    @Test
    void aMadeRendererIsKeptAndNotMadeAgain() {
        Map<String, Optional<String>> made = new HashMap<>();
        assertNull(Client1165.keepIfMade(made, "item", () -> "renderer"));
        assertNull(Client1165.keepIfMade(made, "item", () -> { throw new IllegalStateException("asked twice"); }));
        assertEquals(Optional.of("renderer"), made.get("item"));
    }

    @Test
    void aFailureLeavesTheItemForTheDraw() {
        Map<String, Optional<String>> made = new HashMap<>();
        assertNotNull(Client1165.keepIfMade(made, "a", () -> { throw new NoClassDefFoundError("x"); }));
        assertNull(Client1165.keepIfMade(made, "b", () -> null));
        assertFalse(made.containsKey("a"));
        assertFalse(made.containsKey("b"));
    }
}
