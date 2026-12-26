package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Only rectangles that lie at one depth may stay in a batch the game sorts by depth. */
class GuiHoldDepthTest {
    @Test
    void flatRectangleHasOneDepth() {
        List<double[]> flat = List.of(new double[] {1, 2, 5}, new double[] {9, 2, 5}, new double[] {9, 7, 5}, new double[] {1, 7, 5});
        assertEquals(25.0F, GuiHold.depth(flat, 0, 0, 1, 20));
    }

    @Test
    void tiltedRectangleHasNone() {
        List<double[]> tilted = List.of(new double[] {1, 2, 5}, new double[] {9, 2, 5}, new double[] {9, 7, 6}, new double[] {1, 7, 6});
        assertTrue(Float.isNaN(GuiHold.depth(tilted, 0, 0, 1, 0)));
        // flat for the mod, tilted by its pose
        List<double[]> flat = List.of(new double[] {1, 2, 5}, new double[] {9, 2, 5});
        assertTrue(Float.isNaN(GuiHold.depth(flat, 0.5F, 0, 1, 0)));
        assertTrue(Float.isNaN(GuiHold.depth(List.of(), 0, 0, 1, 0)));
    }
}
