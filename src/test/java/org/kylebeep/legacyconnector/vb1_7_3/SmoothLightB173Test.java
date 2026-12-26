package org.kylebeep.legacyconnector.vb1_7_3;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Beta read the light inside a neighbouring block: none in one that lets no light in, unless it shines. */
class SmoothLightB173Test {
    @Test
    void onlyABlockWithoutLightInItIsDark() {
        assertEquals(0.2F, LegacyB173Block.shade(255, 0), "a full cube, and the stairs of a mod");
        assertEquals(1.0F, LegacyB173Block.shade(0, 0), "glass, a fence");
        assertEquals(1.0F, LegacyB173Block.shade(1, 0), "leaves");
        assertEquals(1.0F, LegacyB173Block.shade(255, 15), "a lamp");
    }
}
