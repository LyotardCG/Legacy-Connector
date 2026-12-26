package org.kylebeep.legacyconnector.v1_12_2.dimension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.world.WorldProvider;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.SkyProviders1122;

/** A mod dimension's provider says whether map markers spin there and where its horizon lies. */
class DimensionLooks1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static WorldProvider plain(int id) {
        var p = new SkyProviders1122.Plain();
        p.setDimension(id);
        return p;
    }

    @Test
    void markersSpinInDimensionsWithANegativeNumber() {
        assertTrue(DimensionLooks1122.spins(plain(-7), "Steve", 1, 2, 98));
        assertFalse(DimensionLooks1122.spins(plain(0), "Steve", 1, 2, 98));
        assertFalse(DimensionLooks1122.spins(plain(7), "Steve", 1, 2, 98));
    }

    @Test
    void aProvidersOwnAnswerCounts() {
        assertTrue(DimensionLooks1122.spins(new SkyProviders1122.Own(), "Steve", 1, 2, 98));
        assertFalse(DimensionLooks1122.spins(new SkyProviders1122.Own(), "Alex", 1, 2, 98));
    }

    @Test
    void onlyAnOwnHorizonReplacesTheGames() {
        assertEquals(36.0D, DimensionLooks1122.ownHorizon(new SkyProviders1122.Own()));
        assertNull(DimensionLooks1122.ownHorizon(plain(7)));
    }
}
