package org.kylepitcock.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class LadderPlacement1710Test {
    @Test
    void clickedSideWinsWhenItsWallIsSolid() {
        assertEquals(2, LadderPlacement1710.meta(2, 0, true, true, true, true));
        assertEquals(3, LadderPlacement1710.meta(3, 0, true, true, true, true));
        assertEquals(4, LadderPlacement1710.meta(4, 0, true, true, true, true));
        assertEquals(5, LadderPlacement1710.meta(5, 0, true, true, true, true));
    }

    @Test
    void sideZeroTakesTheWallThatHoldsIt() {
        // a mod placing from code (Invasion's Pig Engineer passes side 0 and meta 0): one solid wall each
        assertEquals(2, LadderPlacement1710.meta(0, 0, true, false, false, false));
        assertEquals(3, LadderPlacement1710.meta(0, 0, false, true, false, false));
        assertEquals(4, LadderPlacement1710.meta(0, 0, false, false, true, false));
        assertEquals(5, LadderPlacement1710.meta(0, 0, false, false, false, true));
    }

    @Test
    void clickedSideWithoutWallFallsBackToAnyWall() {
        assertEquals(4, LadderPlacement1710.meta(2, 0, false, false, true, false));
    }

    @Test
    void noWallKeepsTheMetadata() {
        assertEquals(0, LadderPlacement1710.meta(1, 0, false, false, false, false));
        assertEquals(3, LadderPlacement1710.meta(1, 3, false, false, false, false));
    }
}
