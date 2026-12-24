package org.kylepitcock.legacyconnector.core.glsl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.junit.jupiter.api.Test;

/** Texture coordinate generation and the texture matrix on the CPU, for draws a core shader makes (TexGenMesh). */
class TexGenMeshTest {
    /** Object-linear planes s = x, t = z (rows of B), no texture coordinates read (A zero): what the fixed-function program computes. */
    private static Matrix4f[] planes() {
        Matrix4f b = new Matrix4f().zero();
        b.setRow(0, new Vector4f(1, 0, 0, 0));
        b.setRow(1, new Vector4f(0, 0, 1, 0));
        b.setRow(3, new Vector4f(0, 0, 0, 1));
        b.determineProperties();
        Matrix4f a = new Matrix4f().zero();
        a.determineProperties();
        return new Matrix4f[] {a, b};
    }

    @Test
    void planesGiveThePositionsCoordinates() {
        Matrix4f[] p = planes();
        Vector4f out = new Vector4f(), tmp = new Vector4f();
        TexGenMesh.project(0.7F, 0.2F, 3F, 5F, -2F, p[0], p[1], out, tmp);
        assertEquals(3F, out.x, 1e-6F);
        assertEquals(-2F, out.y, 1e-6F);
    }

    /** A texture matrix scaling by 2 and q = 2 (GL divides s and t by q): the vertex's own coordinates come back unchanged. */
    @Test
    void theTextureMatrixAndQAreApplied() {
        Matrix4f a = new Matrix4f().scale(2F, 2F, 1F);
        a.m33(2F);
        Matrix4f b = new Matrix4f().zero();
        b.determineProperties();
        Vector4f out = new Vector4f(), tmp = new Vector4f();
        TexGenMesh.project(0.25F, 0.5F, 9F, 9F, 9F, a, b, out, tmp);
        assertEquals(0.25F, out.x, 1e-6F);
        assertEquals(0.5F, out.y, 1e-6F);
    }

    @Test
    void verticesWithCoordinatesAreRewrittenInPlace() {
        int stride = 20; // position (12) + uv (8)
        ByteBuffer buf = ByteBuffer.allocate(stride * 2).order(ByteOrder.nativeOrder());
        float[][] v = {{1, 0, 4, 0.5F, 0.5F}, {-2, 7, 6, 0.1F, 0.9F}};
        for (int i = 0; i < 2; i++) for (int j = 0; j < 5; j++) buf.putFloat(i * stride + j * 4, v[i][j]);
        Matrix4f[] p = planes();
        TexGenMesh.generate(buf, 2, stride, 0, 12, p[0], p[1]);
        assertEquals(1F, buf.getFloat(12), 1e-6F);
        assertEquals(4F, buf.getFloat(16), 1e-6F);
        assertEquals(-2F, buf.getFloat(stride + 12), 1e-6F);
        assertEquals(6F, buf.getFloat(stride + 16), 1e-6F);
        assertEquals(7F, buf.getFloat(stride + 4), 1e-6F); // the position stays
    }

    @Test
    void formatsWithoutCoordinatesWidenToVanillaFormats() {
        assertEquals(DefaultVertexFormat.POSITION_TEX_COLOR, TexGenMesh.widen(DefaultVertexFormat.POSITION_COLOR));
        assertEquals(DefaultVertexFormat.POSITION_TEX, TexGenMesh.widen(DefaultVertexFormat.POSITION));
        assertEquals(DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP, TexGenMesh.widen(DefaultVertexFormat.POSITION_COLOR_LIGHTMAP));
        assertNull(TexGenMesh.widen(DefaultVertexFormat.POSITION_COLOR_NORMAL));
        // every element of the source format is in the widened one, so the copy keeps them all
        for (VertexFormatElement e : DefaultVertexFormat.POSITION_COLOR_LIGHTMAP.getElements())
            assertEquals(true, DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP.contains(e));
    }
}
