package org.kylebeep.legacyconnector.v1_18_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

/** How often a monster may spawn at a light: up to 1.17.1 the block light only raised the light that is drawn against, 1.18 forbade it. */
class MonsterLight1182Test {
    private static double part(int sky, int block, boolean noBlockLight) {
        RandomSource random = RandomSource.create(7);
        int n = 0, of = 80000;
        for (int i = 0; i < of; i++) if (MonsterLight1182.dark(() -> sky, () -> noBlockLight ? block : 0, () -> Math.max(sky, block), random)) n++;
        return n / (double) of;
    }

    @Test
    void blockLightUpTo1171() {
        assertEquals(1.0, part(0, 0, false));
        assertEquals(5 / 8.0, part(0, 3, false), 0.01);
        assertEquals(1 / 8.0, part(0, 7, false), 0.01);
        assertEquals(0.0, part(0, 8, false));
    }

    @Test
    void noBlockLightIn1182() {
        assertEquals(1.0, part(0, 0, true));
        assertEquals(0.0, part(0, 1, true));
    }

    @Test
    void skyLightInBoth() {
        double seven = part(7, 0, false);
        assertEquals(25 / 32.0 / 8.0, seven, 0.01);
        assertEquals(seven, part(7, 0, true), 0.01);
        assertTrue(part(15, 0, false) == 0.0);
    }
}
