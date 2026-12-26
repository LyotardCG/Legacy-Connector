package org.kylebeep.legacyconnector.core.glsl;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import org.junit.jupiter.api.Test;

class UserAttributesTest {
    @Test
    void expandsPrimitivesToTrianglesQuadsAndLines() {
        int[] v = {0, 1, 2, 3, 4};
        assertArrayEquals(new int[] {0, 1, 2}, UserAttributes.expand(4, v)); // TRIANGLES: whole primitives only
        assertArrayEquals(new int[] {0, 1, 2, 2, 1, 3, 2, 3, 4}, UserAttributes.expand(5, v)); // TRIANGLE_STRIP keeps winding
        assertArrayEquals(new int[] {0, 1, 2, 0, 2, 3, 0, 3, 4}, UserAttributes.expand(6, v)); // TRIANGLE_FAN
        assertArrayEquals(new int[] {0, 1, 1, 2, 2, 3, 3, 4}, UserAttributes.expand(3, v)); // LINE_STRIP
        assertArrayEquals(new int[] {0, 1, 1, 2, 2, 0}, UserAttributes.expand(2, new int[] {0, 1, 2})); // LINE_LOOP closes
        assertArrayEquals(new int[] {0, 1, 3, 2}, UserAttributes.expand(8, new int[] {0, 1, 2, 3})); // QUAD_STRIP
        assertArrayEquals(new int[] {0, 1, 2, 3}, UserAttributes.expand(7, new int[] {0, 1, 2, 3, 4}));
        assertEquals(0, UserAttributes.expand(0, v).length); // GL_POINTS: not carried
        assertEquals(0, UserAttributes.expand(5, new int[] {0, 1}).length);
    }

    @Test
    void fetchReadsTypesStridesAndDefaults() {
        ByteBuffer b = ByteBuffer.allocate(64).order(ByteOrder.nativeOrder());
        // two vertices of (float x, float y, ubyte r, ubyte g, ubyte b, ubyte a): stride 12
        b.putFloat(1f).putFloat(2f).put((byte) 255).put((byte) 0).put((byte) 51).put((byte) 255);
        b.putFloat(3f).putFloat(4f).put((byte) 0).put((byte) 255).put((byte) 0).put((byte) 255);
        var pos = new UserAttributes.Ptr();
        pos.size = 2;
        pos.type = 0x1406;
        pos.stride = 12;
        assertEquals(4f, UserAttributes.fetch(pos, b, 1, 1));
        assertEquals(0f, UserAttributes.fetch(pos, b, 0, 2)); // past the pointer's size: GL's default
        assertEquals(1f, UserAttributes.fetch(pos, b, 0, 3));
        var col = new UserAttributes.Ptr();
        col.size = 4;
        col.type = 0x1401;
        col.normalized = true;
        col.stride = 12;
        col.offset = 8;
        assertEquals(1f, UserAttributes.fetch(col, b, 0, 0));
        assertEquals(0.2f, UserAttributes.fetch(col, b, 0, 2), 1e-6f);
        assertEquals(1f, UserAttributes.fetch(col, b, 1, 1));
        assertEquals(1f, UserAttributes.fetch(pos, b, 99, 0) == 0f ? 1f : 0f); // out of data: default
        col.normalized = false;
        assertEquals(255f, UserAttributes.fetch(col, b, 0, 0));
    }

    /** LWJGL 2's typed client buffers: from the buffer's position on, signed or unsigned as the caller says. */
    @Test
    void clientBuffersKeepTheirComponentType() {
        java.nio.ShortBuffer s = java.nio.ShortBuffer.wrap(new short[] {7, -1, 32767});
        s.position(1);
        org.kylebeep.legacyconnector.compat.jdk.GlCompat.glVertexAttribPointerBuffer(5, 2, true, true, 0, s);
        var p = UserAttributes.pointerOf(5);
        assertEquals(1f, UserAttributes.fetch(p, p.client, 0, 0));
        assertEquals(1, s.position());
        org.kylebeep.legacyconnector.compat.jdk.GlCompat.glVertexAttribPointerBuffer(5, 2, false, false, 0, s);
        p = UserAttributes.pointerOf(5);
        assertEquals(-1f, UserAttributes.fetch(p, p.client, 0, 0));
        assertEquals(32767f, UserAttributes.fetch(p, p.client, 0, 1));
        org.kylebeep.legacyconnector.compat.jdk.GlCompat.glVertexAttribPointerBuffer(5, 1, false, 8, java.nio.DoubleBuffer.wrap(new double[] {1.5, 2.5}));
        p = UserAttributes.pointerOf(5);
        assertEquals(2.5f, UserAttributes.fetch(p, p.client, 1, 0));
    }

    @Test
    void vertexArrayObjectsKeepTheirOwnPointers() {
        int vao = UserAttributes.genVertexArray();
        UserAttributes.bindVertexArray(vao);
        UserAttributes.enable(3, true);
        UserAttributes.divisor(3, 1);
        UserAttributes.bindVertexArray(0);
        assertEquals(true, UserAttributes.isVertexArray(vao));
        UserAttributes.deleteVertexArray(vao);
        assertEquals(false, UserAttributes.isVertexArray(vao));
    }
}
