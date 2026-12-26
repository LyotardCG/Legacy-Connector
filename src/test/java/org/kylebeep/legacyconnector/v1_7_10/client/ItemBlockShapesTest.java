package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** Which item shapes 1.7.10's renderBlockAsItem made of boxes, and that the boxes are well formed. */
class ItemBlockShapesTest {
    @Test
    void wallsGatesFencesAndStairsAreNoCubes() {
        assertTrue(ItemBlockShapes.cube(0));
        for (int type : new int[] {10, 11, 21, 27, 32, 34}) {
            assertFalse(ItemBlockShapes.cube(type));
            double[][] boxes = ItemBlockShapes.boxes(type);
            assertTrue(boxes.length > 1);
            for (double[] b : boxes) {
                assertEquals(6, b.length);
                for (int axis = 0; axis < 3; axis++) assertTrue(b[axis] < b[axis + 3]);
            }
        }
        assertNull(ItemBlockShapes.boxes(1));
        assertNull(ItemBlockShapes.boxes(18));
    }

    @Test
    void theEggStandsOnTheGround() {
        double[][] egg = ItemBlockShapes.boxes(27);
        assertEquals(1.0D, egg[0][4]);
        assertEquals(0.0D, egg[7][1]);
    }
}
