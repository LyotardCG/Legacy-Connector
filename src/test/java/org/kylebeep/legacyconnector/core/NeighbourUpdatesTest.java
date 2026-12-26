package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

/** A legacy write puts updates off only within two blocks of a chunk that is not loaded. */
class NeighbourUpdatesTest {
    private static final NeighbourUpdates.Loaded WEST_MISSING = (cx, cz) -> cx >= 0;

    @Test
    void onlyBesideTheMissingChunk() {
        assertTrue(NeighbourUpdates.besideMissing(new BlockPos(0, 64, 8), WEST_MISSING));
        assertTrue(NeighbourUpdates.besideMissing(new BlockPos(1, 64, 8), WEST_MISSING));
        assertFalse(NeighbourUpdates.besideMissing(new BlockPos(2, 64, 8), WEST_MISSING));
        assertFalse(NeighbourUpdates.besideMissing(new BlockPos(15, 64, 8), WEST_MISSING));
    }

    @Test
    void theDiagonalChunkCounts() {
        assertTrue(NeighbourUpdates.besideMissing(new BlockPos(-1, 64, 15), (cx, cz) -> !(cx == 0 && cz == 1)));
        assertFalse(NeighbourUpdates.besideMissing(new BlockPos(-1, 64, 8), (cx, cz) -> !(cx == 0 && cz == 1)));
    }

    @Test
    void theMiddleOfAChunkAsksNothing() {
        assertFalse(NeighbourUpdates.besideMissing(new BlockPos(8, 64, -8), (cx, cz) -> {
            throw new AssertionError("asked for a chunk");
        }));
    }
}
