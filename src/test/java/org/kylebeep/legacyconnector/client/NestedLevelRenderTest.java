package org.kylebeep.legacyconnector.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.junit.jupiter.api.Test;

/** The projections of a level view nested in the frame ({@link NestedLevelRender}): the clip plane as the near plane, and the culling one. */
class NestedLevelRenderTest {
    private static final Matrix4f PROJECTION = new Matrix4f().setPerspective((float) Math.toRadians(70), 16F / 9F, 0.05F, 768F);

    private static float side(float[] p, Vector4f eye) {
        return p[0] * eye.x + p[1] * eye.y + p[2] * eye.z + p[3];
    }

    private static boolean inside(Vector4f clip) {
        return clip.w > 0 && Math.abs(clip.x) <= clip.w && Math.abs(clip.y) <= clip.w && Math.abs(clip.z) <= clip.w * 1.00001F;
    }

    @Test
    void thePlaneCutsAndThePixelsStay() {
        // a wall 5 blocks in front, straight and slanted
        for (float[] plane : new float[][] {{0, 0, -1, -5}, {0.6F, 0, -0.8F, -3}, {0, -0.8F, -0.6F, -2}}) {
            Matrix4f used = NestedLevelRender.clipped(PROJECTION, plane);
            int kept = 0, cut = 0;
            for (float z = -0.5F; z > -200; z *= 1.3F) for (float x = -0.9F; x < 1; x += 0.3F) for (float y = -0.9F; y < 1; y += 0.3F) {
                Vector4f eye = PROJECTION.invert(new Matrix4f()).transform(new Vector4f(x, y, 0, 1));
                eye.div(eye.w);
                eye.mul(z / eye.z);
                eye.w = 1;
                Vector4f before = PROJECTION.transform(new Vector4f(eye)), after = used.transform(new Vector4f(eye));
                assertEquals(before.x, after.x, 1e-3F);
                assertEquals(before.y, after.y, 1e-3F);
                assertEquals(before.w, after.w, 1e-3F);
                float d = side(plane, eye);
                if (Math.abs(d) < 0.01F) continue;
                assertEquals(d > 0, inside(after), eye + " at " + d);
                if (d > 0) kept++;
                else cut++;
            }
            assertTrue(kept > 50 && cut > 50, kept + " " + cut);
        }
    }

    @Test
    void nearerStaysNearer() {
        Matrix4f used = NestedLevelRender.clipped(PROJECTION, new float[] {0, 0, -1, -5});
        float last = -2;
        for (float z = -5.1F; z > -300; z *= 1.2F) {
            Vector4f c = used.transform(new Vector4f(0, 0, z, 1));
            assertTrue(c.z / c.w > last, "depth grows at " + z);
            last = c.z / c.w;
        }
    }

    /** Why the depth is emptied after a clipped view: compared as it is, the whole view would hide what is drawn on the opening. */
    @Test
    void theClippedViewIsNearerThanTheOpening() {
        Matrix4f used = NestedLevelRender.clipped(PROJECTION, new float[] {0, 0, -1, -5});
        Vector4f opening = PROJECTION.transform(new Vector4f(0, 0, -5, 1)), behind = used.transform(new Vector4f(0, 0, -7, 1));
        assertTrue(behind.z / behind.w < opening.z / opening.w);
        assertTrue(!used.equals(PROJECTION));
    }

    @Test
    void aPlaneTheEyeIsNotBehindChangesNothing() {
        assertSame(PROJECTION, NestedLevelRender.clipped(PROJECTION, new float[] {0, 0, -1, 0}));
        assertSame(PROJECTION, NestedLevelRender.clipped(PROJECTION, new float[] {0, 0, 1, 5}));
        // behind the view: keeps nothing of it
        assertSame(PROJECTION, NestedLevelRender.clipped(PROJECTION, new float[] {0, 0, 1, -5}));
    }

    @Test
    void cullingStartsAtTheEyeWhateverTheNearPlane() {
        Matrix4f used = NestedLevelRender.clipped(PROJECTION, new float[] {0, 0, -1, -30});
        Frustum cull = new Frustum(new Matrix4f(), NestedLevelRender.forCulling(used));
        cull.prepare(0, 0, 0);
        assertTrue(cull.isVisible(new AABB(-1, -1, -4, 1, 1, -2)), "in front of the clip plane");
        assertTrue(cull.isVisible(new AABB(-1, -1, -3000, 1, 1, -2900)), "beyond the far plane");
        assertTrue(!cull.isVisible(new AABB(-1, -1, 5, 1, 1, 7)), "behind the eye");
        assertTrue(!cull.isVisible(new AABB(50, -1, -4, 52, 1, -2)), "beside the view");
        Frustum pick = new Frustum(new Matrix4f(), used);
        pick.prepare(0, 0, 0);
        assertTrue(!pick.isVisible(new AABB(-1, -1, -20, 1, 1, -10)), "behind the clip plane");
        assertTrue(pick.isVisible(new AABB(-1, -1, -50, 1, 1, -40)), "past it");
        // the vanilla search widens the frustum until it holds the camera's cube: it must come to an end
        cull.offsetToFullyIncludeCameraCube(8);
    }

    @Test
    void anOrthographicProjectionIsKept() {
        Matrix4f ortho = new Matrix4f().setOrtho(-10, 10, -10, 10, 1, 100);
        assertSame(ortho, NestedLevelRender.forCulling(ortho));
    }

    /** GL compares the reference with the stencil, in that order. */
    @Test
    void theProbeCountsWhatTheStencilTestLetsThrough() {
        assertTrue(NestedLevelProbe.passes(0x0202, 1, 1) && !NestedLevelProbe.passes(0x0202, 1, 0)); // GL_EQUAL
        assertTrue(NestedLevelProbe.passes(0x0203, 0, 1) && !NestedLevelProbe.passes(0x0203, 2, 1)); // GL_LEQUAL
        assertTrue(NestedLevelProbe.passes(0x0207, 5, 0) && !NestedLevelProbe.passes(0x0200, 0, 0)); // GL_ALWAYS, GL_NEVER
    }
}
