package org.kylebeep.legacyconnector.v1_12_2.adapter;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Hits of the shape sampling rays in the neighbouring cell are no part of this cell's shape. */
class SampledShapeCell1122Test {
    @Test
    void onlyHitsReachingIntoTheCellCount() {
        assertTrue(Legacy1122BlockCore.besideCell(-0.125, 0));
        assertTrue(Legacy1122BlockCore.besideCell(1, 1.125));
        assertFalse(Legacy1122BlockCore.besideCell(0.875, 1));
        assertFalse(Legacy1122BlockCore.besideCell(-0.125, 0.25));
        assertFalse(Legacy1122BlockCore.besideCell(0, 0));
        assertFalse(Legacy1122BlockCore.besideCell(1, 1));
    }
}
