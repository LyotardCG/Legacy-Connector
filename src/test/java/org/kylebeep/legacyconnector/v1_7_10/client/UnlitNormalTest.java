package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

/** What is drawn with GL lighting off has its full colour under each pair of lights the game sets ({@code Lighting}). */
class UnlitNormalTest {
    private static Vector3f v(float x, float y, float z) {
        return new Vector3f(x, y, z).normalize();
    }

    private static void full(Vector3f a, Vector3f b) {
        float[] n = UnlitNormal.of(a, b);
        assertEquals(1.0F, UnlitNormal.light(new Vector3f(n[0], n[1], n[2]), a, b), 2e-3);
        assertEquals(1.0F, new Vector3f(n[0], n[1], n[2]).length(), 1e-4);
    }

    @Test
    void straightUpStaysInTheLevel() {
        assertSame(UnlitNormal.UP, UnlitNormal.of(v(0.2F, 1.0F, -0.7F), v(-0.2F, 1.0F, 0.7F)));
    }

    @Test
    void theFigureInTheInventoryIsFullyLit() {
        Vector3f a = v(0.2F, -1.0F, 1.0F), b = v(-0.2F, -1.0F, 0.0F);
        assertEquals(0.4F, UnlitNormal.light(new Vector3f(0, 1, 0), a, b), 1e-6); // what it was
        full(a, b);
    }

    @Test
    void oppositeLightsOfTheNether() {
        full(v(0.2F, 1.0F, -0.7F), v(-0.2F, -1.0F, 0.7F));
    }

    @Test
    void theAnswerFollowsTheLights() {
        full(v(0.2F, -1.0F, 1.0F), v(-0.2F, -1.0F, 0.0F));
        assertSame(UnlitNormal.UP, UnlitNormal.of(v(0.2F, 1.0F, -0.7F), v(-0.2F, 1.0F, 0.7F)));
    }
}
