package org.kylepitcock.legacyconnector.core.glsl;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.ByteBuffer;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** The lights a mod recoloured, through the vertex colours of a draw a core shader makes (LightTint). */
class LightTintTest {
    private static final Vector3f L0 = new Vector3f(0, 1, 0), L1 = new Vector3f(1, 0, 0);

    @AfterEach
    void reset() {
        GameLights.restore(new GameLights.State());
    }

    @Test
    void theGameLightsChangeNothing() {
        float[] f = new float[3];
        GameLights.State s = new GameLights.State();
        for (float[] n : new float[][] {{0, 1, 0}, {1, 0, 0}, {0, 0, 1}, {0.6F, 0.8F, 0}}) {
            LightTint.factor(n[0], n[1], n[2], L0, L1, L0, L1, s, f);
            for (int c = 0; c < 3; c++) assertEquals(1F, f[c], 1e-6F);
        }
    }

    /** IE's circuit layer: LIGHT1 diffuse (0.5, 0.2, 0); a face lit by LIGHT1 alone turns orange (0.9, 0.6, 0.4 of 1.0). */
    @Test
    void anOrangeLight1() {
        GameLights.light(GameLights.GL_LIGHT0 + 1, GameLights.GL_DIFFUSE, new float[] {0.5F, 0.2F, 0F, 0.5F}, new Matrix4f());
        float[] f = new float[3];
        LightTint.factor(1, 0, 0, L0, L1, L0, L1, GameLights.current(), f);
        assertEquals(0.9F, f[0], 1e-6F);
        assertEquals(0.6F, f[1], 1e-6F);
        assertEquals(0.4F, f[2], 1e-6F);
    }

    /** The colour bytes of each vertex are scaled by its normal's factor; alpha and the other bytes stay. */
    @Test
    void scalesTheColourBytes() {
        GameLights.light(GameLights.GL_LIGHT0 + 1, GameLights.GL_DIFFUSE, new float[] {0.5F, 0.2F, 0F, 0.5F}, new Matrix4f());
        // vertex: colour rgba (4 bytes) + normal xyz pad (4 bytes)
        ByteBuffer b = ByteBuffer.allocate(16);
        b.put(0, (byte) 200).put(1, (byte) 200).put(2, (byte) 200).put(3, (byte) 255).put(4, (byte) 127);
        b.put(8, (byte) 200).put(9, (byte) 200).put(10, (byte) 200).put(11, (byte) 255).put(13, (byte) 127);
        LightTint.scale(b, 2, 8, 0, 4, L0, L1, L0, L1, GameLights.current());
        assertEquals(180, b.get(0) & 0xFF);
        assertEquals(120, b.get(1) & 0xFF);
        assertEquals(80, b.get(2) & 0xFF);
        assertEquals(255, b.get(3) & 0xFF);
        // facing LIGHT0 only: unchanged
        assertEquals(200, b.get(8) & 0xFF);
        assertEquals(200, b.get(10) & 0xFF);
    }
}
