package org.kylebeep.legacyconnector.v1_7_10.dimension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.world.WorldProvider;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.SkyProviders1710;

/** A mod dimension's provider says whether map markers spin there and where its horizon lies. */
class DimensionLooks1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static WorldProvider plain(int id) {
        var p = new SkyProviders1710.Plain();
        p.dimensionId = id;
        return p;
    }

    @Test
    void markersSpinInDimensionsWithANegativeNumber() {
        assertTrue(DimensionLooks1710.spins(plain(-7), "Steve", 1, 2, 98));
        assertFalse(DimensionLooks1710.spins(plain(0), "Steve", 1, 2, 98));
        assertFalse(DimensionLooks1710.spins(plain(7), "Steve", 1, 2, 98));
    }

    @Test
    void aProvidersOwnAnswerCounts() {
        assertTrue(DimensionLooks1710.spins(new SkyProviders1710.Own(), "Steve", 1, 2, 98));
        assertFalse(DimensionLooks1710.spins(new SkyProviders1710.Own(), "Alex", 1, 2, 98));
    }

    @Test
    void onlyAnOwnHorizonReplacesTheGames() {
        assertEquals(0.0D, DimensionLooks1710.ownHorizon(new SkyProviders1710.Own()));
        assertNull(DimensionLooks1710.ownHorizon(plain(7)));
    }
}
