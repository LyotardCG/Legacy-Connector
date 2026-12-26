package org.kylebeep.legacyconnector.vb1_7_3;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

/** Beta's vanilla blocks as mods that mine for themselves ask them (#721, Beta lane). */
class VanillaDropsB173Test {
    private final Random random = new Random(7);

    @Test
    void oresDropWhatTheyHold() {
        assertEquals(4, VanillaDropsB173.id(1, 0, random));
        assertEquals(263, VanillaDropsB173.id(16, 0, random));
        assertEquals(264, VanillaDropsB173.id(56, 0, random));
        assertEquals(331, VanillaDropsB173.id(74, 0, random));
        assertEquals(351, VanillaDropsB173.id(21, 0, random));
        assertEquals(4, VanillaDropsB173.meta(21, 0));
        for (int i = 0; i < 50; i++) {
            int lapis = VanillaDropsB173.count(21, random), redstone = VanillaDropsB173.count(73, random);
            assertTrue(lapis >= 4 && lapis <= 8 && redstone >= 4 && redstone <= 5);
        }
    }

    /** Iron and gold ore dropped themselves in Beta: the raw metal of 1.17 never shows here. */
    @Test
    void ironAndGoldOreDropThemselves() {
        assertEquals(15, VanillaDropsB173.id(15, 0, random));
        assertEquals(14, VanillaDropsB173.id(14, 0, random));
        assertEquals(1, VanillaDropsB173.count(15, random));
    }

    @Test
    void metadataAndNothing() {
        assertEquals(14, VanillaDropsB173.meta(35, 14));
        assertEquals(2, VanillaDropsB173.meta(18, 10));
        assertEquals(0, VanillaDropsB173.meta(61, 3));
        assertEquals(0, VanillaDropsB173.count(20, random));
        assertEquals(0, VanillaDropsB173.id(64, 8, random));
        assertEquals(-1, VanillaDropsB173.id(59, 3, random));
    }
}
