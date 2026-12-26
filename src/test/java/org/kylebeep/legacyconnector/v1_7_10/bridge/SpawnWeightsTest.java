package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** 1.7 made the overworld's monster weights ten times as large; a 1.6.4 or older mod's number is on the old scale. */
class SpawnWeightsTest {
    @Test
    void onlyOldModsMonstersInTheOverworldAreScaled() {
        assertEquals(30, LegacyEntitySpawns.presentWeight(3, true, true, true));
        assertEquals(3, LegacyEntitySpawns.presentWeight(3, false, true, true));
        assertEquals(3, LegacyEntitySpawns.presentWeight(3, true, false, true));
        assertEquals(3, LegacyEntitySpawns.presentWeight(3, true, true, false));
        assertEquals(Integer.MAX_VALUE, LegacyEntitySpawns.presentWeight(Integer.MAX_VALUE, true, true, true));
    }
}
