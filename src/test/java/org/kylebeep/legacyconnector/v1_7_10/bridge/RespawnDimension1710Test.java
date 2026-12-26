package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.world.WorldProvider;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.RespawnRules1710;

/** Where a mod's own respawn request puts the player. */
class RespawnDimension1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void theNamedDimensionCountsUnlessNobodyRespawnsThere() {
        Map<Integer, WorldProvider> worlds = Map.of(0, new RespawnRules1710(true, 9), 7, new RespawnRules1710(true, 9), 8, new RespawnRules1710(false, 7));
        assertEquals(0, DimensionHooks1710.respawnDimension(0, worlds::get, null));
        assertEquals(7, DimensionHooks1710.respawnDimension(7, worlds::get, null));
        assertEquals(7, DimensionHooks1710.respawnDimension(8, worlds::get, null), "its provider's answer");
        assertEquals(0, DimensionHooks1710.respawnDimension(55, worlds::get, null), "no such world");
    }
}
