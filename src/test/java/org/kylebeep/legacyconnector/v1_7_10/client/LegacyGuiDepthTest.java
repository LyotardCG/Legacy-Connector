package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

class LegacyGuiDepthTest {
    /** The projection 1.7.10's EntityRenderer.setupOverlayRendering made, which mods set again themselves. */
    private static final Matrix4f OLD_PROJECTION = new Matrix4f().setOrtho(0, 640, 360, 0, 1000, 3000);

    private static float clipZ(Matrix4f modelView, float z) {
        return OLD_PROJECTION.transformProject(modelView.transformPosition(new Vector3f(10, 10, z))).z;
    }

    @Test
    void aHudDrawnUnderTheOldProjectionIsInsideItsRange() {
        for (float layer : new float[] {0, 200, 2600, 5000}) {
            Matrix4f pose = new Matrix4f().translation(0, 0, -11000 + layer);
            assertTrue(Math.abs(clipZ(pose, 0)) > 1, "the modern depth is clipped: the premise of the move");
            Matrix4f moved = new Matrix4f(pose).translateLocal(0, 0, LegacyGuiDepth.shift(pose));
            assertEquals(0, clipZ(moved, 0), 1e-4f);
            assertTrue(Math.abs(clipZ(moved, 300)) < 1);
        }
    }

    @Test
    void theMoveKeepsScaleAndPositionAndIsTakenBack() {
        Matrix4f pose = new Matrix4f().translation(3, 4, -10500).scale(2);
        float shift = LegacyGuiDepth.shift(pose);
        Matrix4f moved = new Matrix4f(pose).translateLocal(0, 0, shift);
        assertEquals(new Vector3f(23, 24, -2000), moved.transformPosition(new Vector3f(10, 10, 0)));
        assertTrue(moved.translateLocal(0, 0, -shift).equals(pose, 1e-3f));
    }

    /** glPushMatrix begins the projection before glLoadIdentity and glOrtho replace it. */
    @Test
    void onlyAModelViewTheCodeLeftAloneIsMoved() {
        Matrix4f pose = new Matrix4f().translation(3, 4, -10600);
        float begun = pose.m32();
        assertTrue(LegacyGuiDepth.untouched(pose, begun));
        assertTrue(LegacyGuiDepth.untouched(new Matrix4f(pose).translate(5, 5, 0).scale(2), begun), "moved on the screen only");
        assertFalse(LegacyGuiDepth.untouched(new Matrix4f(), begun), "glLoadIdentity in the model-view");
        assertFalse(LegacyGuiDepth.untouched(new Matrix4f(), Float.NaN), "the identity was loaded before the projection");
        float shift = LegacyGuiDepth.shift(pose);
        pose.translateLocal(0, 0, shift);
        assertFalse(LegacyGuiDepth.untouched(pose, begun));
        assertTrue(LegacyGuiDepth.untouched(pose.translateLocal(0, 0, -shift), begun), "back under the game's projection, it can move again");
    }

    @Test
    void unfoldingLeavesOnlyWhatTheHandlerMoved() {
        Matrix4f base = new Matrix4f().translation(0, 0, -11000);
        Matrix4f layer = new Matrix4f().translation(0, 0, 400);
        Matrix4f folded = new Matrix4f(layer).mulLocal(base);
        float shift = LegacyGuiDepth.shift(folded);
        folded.translateLocal(0, 0, shift);
        assertTrue(LegacyGuiDepth.unfold(new Matrix4f(folded), base, shift).equals(layer, 1e-3f), "a handler that moved nothing");
        Matrix4f raised = LegacyGuiDepth.unfold(new Matrix4f(folded).translate(0, -6, 0), base, shift);
        assertTrue(raised.equals(new Matrix4f(layer).translate(0, -6, 0), 1e-3f), "a handler that raised the element");
    }
}
