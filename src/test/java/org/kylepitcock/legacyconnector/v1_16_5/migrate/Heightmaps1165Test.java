package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** 1.16's heightmaps read 0 for an empty column (the world's floor); 1.21.1's read the minimum height. */
class Heightmaps1165Test {
    @Test
    void anEmptyColumnReadsZeroAsIn116() {
        assertEquals(0, Heightmaps1165.legacyHeight(-64, -64));
        assertEquals(68, Heightmaps1165.legacyHeight(68, -64));
        assertEquals(-12, Heightmaps1165.legacyHeight(-12, -64), "a height below 0 stays as 1.21.1 answers it");
        assertEquals(0, Heightmaps1165.legacyHeight(0, 0));
    }
}
