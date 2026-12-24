package org.kylepitcock.legacyconnector.core.glsl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import org.joml.Matrix4f;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.lwjgl.system.MemoryUtil;

/** GL line stipple: a line is cut into the runs of window pixels whose pattern bit {@code (s / factor) mod 16} is set. */
class LineStippleTest {
    @AfterEach
    void reset() {
        LineStipple.set(1, (short) 0xFFFF);
        LineStipple.enable(false);
    }

    /** POSITION_COLOR vertices (x, y, z floats, then RGBA bytes) in a direct buffer. */
    private static ByteBuffer lines(float[][] xy, int[][] rgba) {
        ByteBuffer b = MemoryUtil.memAlloc(xy.length * 16).order(ByteOrder.nativeOrder());
        for (int i = 0; i < xy.length; i++) {
            b.putFloat(i * 16, xy[i][0]).putFloat(i * 16 + 4, xy[i][1]).putFloat(i * 16 + 8, 0);
            for (int k = 0; k < 4; k++) b.put(i * 16 + 12 + k, (byte) rgba[i][k]);
        }
        return b;
    }

    private static float x(MeshData mesh, int vertex) {
        return mesh.vertexBuffer().getFloat(vertex * 16);
    }

    @Test
    void patternBitsFollowTheFactor() {
        LineStipple.set(2, (short) 0x0003); // bits 0 and 1: fragments 0-3 of every 32 at factor 2
        for (int s = 0; s < 4; s++) assertTrue(LineStipple.on(s), "fragment " + s);
        for (int s = 4; s < 32; s++) assertFalse(LineStipple.on(s), "fragment " + s);
        assertTrue(LineStipple.on(32), "the pattern repeats");
    }

    @Test
    void independentLinesRestartTheCounter() {
        LineStipple.set(1, (short) 0x00FF); // 8 on, 8 off
        // two lines across a 32-pixel-wide window (NDC -1..1 with identity matrices): pieces [0,8) and [16,24) of each
        ByteBuffer in = lines(new float[][] {{-1, 0}, {1, 0}, {-1, 0.5f}, {1, 0.5f}},
                new int[][] {{0, 0, 0, 255}, {255, 255, 255, 255}, {0, 0, 0, 255}, {255, 255, 255, 255}});
        try {
            MeshData mesh = LineStipple.cut(in, 4, DefaultVertexFormat.POSITION_COLOR, false, new Matrix4f(), 32, 32, false);
            try {
                assertEquals(8, mesh.drawState().vertexCount(), "two pieces per line");
                assertEquals(VertexFormat.Mode.DEBUG_LINES, mesh.drawState().mode());
                float[] expected = {-1, -0.5f, 0, 0.5f};
                for (int line = 0; line < 2; line++)
                    for (int v = 0; v < 4; v++) assertEquals(expected[v], x(mesh, line * 4 + v), 1e-5, "line " + line + " vertex " + v);
                assertEquals(64, mesh.vertexBuffer().get(1 * 16 + 12) & 0xFF, "colour interpolated to the piece's end (8 of 32 pixels)");
            } finally {
                mesh.close();
            }
        } finally {
            MemoryUtil.memFree(in);
        }
    }

    @Test
    void aStripKeepsCountingAndFlatTakesTheProvokingColour() {
        LineStipple.set(1, (short) 0x00FF);
        // a strip of two 12-pixel segments: the counter runs on (on 0-7, off 8-15, on 16-23), so the second segment draws its pixels 4-11
        ByteBuffer in = lines(new float[][] {{-1, 0}, {-0.25f, 0}, {0.5f, 0}},
                new int[][] {{0, 0, 0, 255}, {100, 100, 100, 255}, {200, 200, 200, 255}});
        try {
            MeshData mesh = LineStipple.cut(in, 3, DefaultVertexFormat.POSITION_COLOR, true, new Matrix4f(), 32, 32, true);
            try {
                assertEquals(4, mesh.drawState().vertexCount());
                assertEquals(-1f, x(mesh, 0), 1e-5);
                assertEquals(-0.5f, x(mesh, 1), 1e-5);
                assertEquals(0f, x(mesh, 2), 1e-5);
                assertEquals(0.5f, x(mesh, 3), 1e-5);
                assertEquals(100, mesh.vertexBuffer().get(12) & 0xFF, "flat: the first segment's pieces take its second vertex's colour");
                assertEquals(200, mesh.vertexBuffer().get(2 * 16 + 12) & 0xFF, "flat: the second segment's pieces take its second vertex's colour");
            } finally {
                mesh.close();
            }
        } finally {
            MemoryUtil.memFree(in);
        }
    }

    @Test
    void cutPointsArePerspectiveCorrect() {
        // window fraction t between endpoints with w 1 and 3: the object-space parameter is t*wa / (t*wa + (1-t)*wb)
        assertEquals(0.25f, LineStipple.objectParam(0.5f, 1, 3), 1e-6);
        assertEquals(0.5f, LineStipple.objectParam(0.5f, 2, 2), 1e-6);
        assertEquals(1f, LineStipple.objectParam(1f, 1, 3), 1e-6);
    }
}
