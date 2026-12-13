package org.kylepitcock.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class GenerationSafeTest {
    @Test
    void initialMotionSpansTheModernConstructorsRange() {
        // new ItemEntity(level, x, y, z, stack) draws level.random.nextDouble() * 0.2 - 0.1 for x and z
        assertEquals(-0.1D, GenerationSafe.initialMotion(0.0D), 1.0E-12);
        assertEquals(0.0D, GenerationSafe.initialMotion(0.5D), 1.0E-12);
        assertEquals(0.1D, GenerationSafe.initialMotion(1.0D), 1.0E-12);
    }
}
