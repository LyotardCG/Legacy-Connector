package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.junit.jupiter.api.Test;

/** Forge 36's last lightmap coordinates, 1.16's fog state and texture coordinate generation (GlFixed1165). */
class GlFixed1165Test {
    @Test
    void theLastLightmapCoordinatesAreKept() {
        GlFixed1165.multiTexCoord2f(0x84C1, 240.0F, 120.0F);
        GlFixed1165.multiTexCoord2f(0x84C0, 1.0F, 1.0F);
        assertEquals(240.0F, GlFixed1165.lastBrightnessX());
        assertEquals(120.0F, GlFixed1165.lastBrightnessY());
        assertFalse(new FogState1165().enable.enabled);
    }

    /** The coordinates the fixed-function program computes: a * (u, v, 0, 1) + b * (position, 1). */
    private static Vector4f coords(Matrix4f[] ab, float u, float v, Vector4f position) {
        Vector4f fromUv = new Vector4f(u, v, 0, 1).mul(ab[0]);
        Vector4f fromPosition = new Vector4f(position).mul(ab[1]);
        return fromUv.add(fromPosition);
    }

    private static void assertVec(Vector4f expected, Vector4f actual) {
        assertEquals(expected.x, actual.x, 1.0E-5F, "s");
        assertEquals(expected.y, actual.y, 1.0E-5F, "t");
        assertEquals(expected.z, actual.z, 1.0E-5F, "r");
        assertEquals(expected.w, actual.w, 1.0E-5F, "q");
    }

    /** A raw glClipPlane (identity model-view) as the programs' columns: on planes in place, off planes (0, 0, 0, 1), nothing when none is on. */
    @Test
    void clipPlanesAreTheProgramsColumns() {
        GlFixed1165.clipPlane(0x3001, 0, 1, 0, -64, new Matrix4f());
        assertNull(GlFixed1165.clip(), "no plane on");
        assertTrue(GlFixed1165.clipEnable(0x3001, true));
        assertFalse(GlFixed1165.clipEnable(0x0BE2, true), "GL_BLEND is GL's");
        Matrix4f[] ab = GlFixed1165.clip();
        // the shader's clipA = eye * LegacyClipA: one signed distance per column
        Vector4f above = new Vector4f(0, 70, 0, 1).mulTranspose(ab[0]);
        Vector4f below = new Vector4f(0, 10, 0, 1).mulTranspose(ab[0]);
        assertEquals(6.0F, above.y, 1.0E-5F);
        assertEquals(-54.0F, below.y, 1.0E-5F, "below the plane: dropped");
        assertEquals(1.0F, below.x, 1.0E-5F, "plane 0 is off");
        assertTrue(GlFixed1165.clipEnabled(1));
        GlFixed1165.clipEnable(0x3001, false);
        assertNull(GlFixed1165.clip());
    }

    /** GL's initial state (nothing generated, identity texture matrix) is plain texturing. */
    @Test
    void initialStateIsPlainTexturing() {
        assertNull(GlFixed1165.texProj(new GlFixed1165.TexUnit(), new Matrix4f()));
    }

    /**
     * The end portal set-up 1.16 mods copied (EnderStorage's): S, T, R object linear with planes x, z and w, Q eye linear with plane y set under a
     * model-view translation. Object linear reads the position as drawn; the eye plane is p * M^-1 of the call, evaluated in the eye space of the draw.
     */
    @Test
    void objectAndEyeLinearPlanes() {
        GlFixed1165.TexUnit u = new GlFixed1165.TexUnit();
        Matrix4f call = new Matrix4f().translation(0, 5, 0);
        for (int i = 0; i < 4; i++) {
            u.on[i] = true;
            u.mode[i] = i == 3 ? GlFixed1165.GL_EYE_LINEAR : GlFixed1165.GL_OBJECT_LINEAR;
        }
        GlFixed1165.texGenPlane(u, 0, GlFixed1165.GL_OBJECT_PLANE, new Vector4f(1, 0, 0, 0), call);
        GlFixed1165.texGenPlane(u, 1, GlFixed1165.GL_OBJECT_PLANE, new Vector4f(0, 0, 1, 0), call);
        GlFixed1165.texGenPlane(u, 2, GlFixed1165.GL_OBJECT_PLANE, new Vector4f(0, 0, 0, 1), call);
        GlFixed1165.texGenPlane(u, 3, GlFixed1165.GL_EYE_PLANE, new Vector4f(0, 1, 0, 0), call);
        Vector4f p = new Vector4f(2, 7, 3, 1);
        // drawn under the identity: the eye position is the position, the eye plane (0, 1, 0, -5)
        assertVec(new Vector4f(2, 3, 1, 2), coords(GlFixed1165.texProj(u, new Matrix4f()), 0.25F, 0.75F, p));
        // drawn under the matrix of the call: the plane comes back to (0, 1, 0, 0) in object space
        assertVec(new Vector4f(2, 3, 1, 7), coords(GlFixed1165.texProj(u, call), 0.25F, 0.75F, p));
    }

    /** Coordinates not generated keep the vertex's; the texture matrix applies to all of them; a non-linear mode keeps the vertex's coordinate. */
    @Test
    void textureMatrixAndUngeneratedCoordinates() {
        GlFixed1165.TexUnit u = new GlFixed1165.TexUnit();
        u.texture.translate(0.5F, 0, 0).scale(2, 2, 2);
        Vector4f p = new Vector4f(2, 7, 3, 1);
        assertVec(new Vector4f(1.0F, 1.5F, 0, 1), coords(GlFixed1165.texProj(u, new Matrix4f()), 0.25F, 0.75F, p));
        u.on[0] = true;
        u.mode[0] = GlFixed1165.GL_OBJECT_LINEAR; // plane (1, 0, 0, 0): s = x
        u.on[1] = true;
        u.mode[1] = 0x2402; // GL_SPHERE_MAP: from the normal, kept as the vertex's t
        assertVec(new Vector4f(4.5F, 1.5F, 0, 1), coords(GlFixed1165.texProj(u, new Matrix4f()), 0.25F, 0.75F, p));
    }
}
