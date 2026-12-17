package org.kylepitcock.legacyconnector.compat.thaumcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class Tc4AspectsTest {
    @Test
    void sharedAspectsKeepTheirName() {
        Map<String, Integer> out = new LinkedHashMap<>();
        Tc4Aspects.add(out, "AER", 4);
        Tc4Aspects.add(out, "aer", 2);
        assertEquals(Map.of("thaumaturge:aer", 6), out);
    }

    @Test
    void droppedAspectsSplitIntoNativeComponents() {
        Map<String, Integer> out = new LinkedHashMap<>();
        Tc4Aspects.add(out, "lucrum", 10); // humanus + fames; fames = victus + vacuos
        assertEquals(5, out.get("thaumaturge:humanus"));
        assertEquals(3, out.get("thaumaturge:victus"));
        assertEquals(3, out.get("thaumaturge:vacuos"));
    }

    @Test
    void everyDroppedAspectEndsInNativeOnes() {
        for (String tag : Tc4Aspects.DROPPED.keySet()) {
            Map<String, Integer> out = new LinkedHashMap<>();
            Tc4Aspects.add(out, tag, 1);
            assertFalse(out.isEmpty(), tag);
            for (String id : out.keySet()) assertTrue(Tc4Aspects.NATIVE.contains(id.substring("thaumaturge:".length())), id);
        }
    }

    @Test
    void customAspectsMapToNothing() {
        Map<String, Integer> out = new LinkedHashMap<>();
        Tc4Aspects.add(out, "magnus", 3);
        assertTrue(out.isEmpty());
        assertFalse(Tc4Aspects.known("magnus"));
    }
}
