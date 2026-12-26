package org.kylebeep.legacyconnector.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.client.renderer.culling.Frustum;
import org.joml.Matrix4f;
import org.junit.jupiter.api.Test;

/** Which cameras a picture can come from, and how many steps the game's frustum search takes for those. */
class CameraWatchTest {
    private static Matrix4f projection(float degrees, float far) {
        return new Matrix4f().perspective((float) Math.toRadians(degrees), 16 / 9.0F, 0.05F, far);
    }

    @Test
    void ordinaryCamerasAreUsable() {
        for (float fov : new float[] {0.5F, 7, 30, 70, 110, 170}) assertTrue(CameraWatch.usable(projection(fov, 2048)), "fov " + fov);
        assertTrue(CameraWatch.usable(new Matrix4f().rotationXYZ(1, 2, 3)));
    }

    @Test
    void aNumberThatIsNoneOrAFlatMatrixIsNot() {
        assertFalse(CameraWatch.usable(projection(Float.NaN, 2048)));
        assertFalse(CameraWatch.usable(projection(70, 2048).mul(new Matrix4f().translation(0, Float.NaN, 0))));
        assertFalse(CameraWatch.usable(new Matrix4f().zero()));
        assertFalse(CameraWatch.usable(new Matrix4f().scaling(0)));
    }

    /** The limit is far above what a real view needs, so it never cuts an ordinary search short. */
    @Test
    void theLimitIsFarAboveARealSearch() {
        for (float fov : new float[] {3, 7, 30, 70, 110}) {
            Frustum frustum = new Frustum(new Matrix4f(), projection(fov, 2048));
            frustum.prepare(3.5, 70, 3.5);
            frustum.offsetToFullyIncludeCameraCube(8);
            assertTrue(fov < 3 || steps(fov) < CameraWatch.MAX_STEPS / 4, fov + ": " + steps(fov));
        }
        assertEquals(false, CameraWatch.endless(CameraWatch.MAX_STEPS - 1, new Matrix4f(), 0, 0, 0));
    }

    /** Steps of 4 until 8 blocks (their diagonal, 14) fit across the narrow side of the view. */
    private static int steps(float fov) {
        return (int) Math.ceil((14 / Math.tan(Math.toRadians(fov / 2)) + 14) / 4);
    }
}
