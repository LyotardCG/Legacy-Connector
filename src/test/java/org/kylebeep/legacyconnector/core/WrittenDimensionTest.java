package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** #106: a mod's copy of transferPlayerToDimension writes player.dimension and asks for the world of that number. */
class WrittenDimensionTest {
    private static final int SPACE = 88, OVERWORLD = 0;
    private final Object space = new Object(), overworld = new Object();

    @Test
    void theWrittenNumberIsReadWhileTheEntityIsStillInItsOldLevel() {
        assertEquals(OVERWORLD, new WrittenDimension(OVERWORLD, space, 7).read(space, 7, SPACE));
    }

    @Test
    void afterTheMoveTheLevelCounts() {
        // on to a third dimension: not the number written for the first journey
        assertEquals(5, new WrittenDimension(OVERWORLD, space, 7).read(overworld, 7, 5));
    }

    @Test
    void aWriteNothingFollowedIsForgottenWithTheTick() {
        assertEquals(SPACE, new WrittenDimension(OVERWORLD, space, 7).read(space, 8, SPACE));
    }
}
