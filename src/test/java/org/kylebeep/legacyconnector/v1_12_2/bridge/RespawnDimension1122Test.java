package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.world.WorldProvider;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.RespawnRules1122;

/** Where a mod's own respawn request puts the player. */
class RespawnDimension1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void theNamedDimensionCountsUnlessNobodyRespawnsThere() {
        Map<Integer, WorldProvider> worlds = Map.of(0, new RespawnRules1122(true, 9), 7, new RespawnRules1122(true, 9), 8, new RespawnRules1122(false, 7));
        assertEquals(0, DimensionHooks1122.respawnDimension(0, worlds::get, null));
        assertEquals(7, DimensionHooks1122.respawnDimension(7, worlds::get, null));
        assertEquals(7, DimensionHooks1122.respawnDimension(8, worlds::get, null), "its provider's answer");
    }
}
