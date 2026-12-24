package org.kylepitcock.legacyconnector.v1_16_5.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.v1_16_5.migrate.GlFixed1165;
import org.kylepitcock.legacyconnector.v1_16_5.migrate.Render1165;

/**
 * 1.16 matrix loads and multiplies from mod buffers of every kind (heap buffers, as LWJGL 2 took them, and direct buffers in the other byte
 * order), at the buffer's position: read through MatrixBuffers, never at a raw address. Checked on the texture matrix, which needs no GL.
 */
class RawGlMatrices1165Test {
    private static final int GL_MODELVIEW = 5888, GL_TEXTURE = 5890;

    @AfterEach
    void reset() {
        Render1165.matrixMode(GL_TEXTURE);
        Render1165.loadIdentity();
        Render1165.matrixMode(GL_MODELVIEW);
    }

    private static Matrix4f texture() {
        Matrix4f[] p = GlFixed1165.texProj(new Matrix4f());
        return p == null ? new Matrix4f() : p[0];
    }

    @Test
    void heapAndForeignOrderBuffersAreReadAtTheirPosition() {
        Render1165.matrixMode(GL_TEXTURE);
        Render1165.loadIdentity();

        FloatBuffer heap = FloatBuffer.allocate(20); // heap buffer, the matrix after four floats
        heap.position(4);
        new Matrix4f().translation(1, 2, 3).get(heap.array(), 4);
        RawGl1165.glLoadMatrixf(heap);
        assertEquals(4, heap.position());

        FloatBuffer swapped = ByteBuffer.allocateDirect(64)
                .order(ByteOrder.nativeOrder() == ByteOrder.BIG_ENDIAN ? ByteOrder.LITTLE_ENDIAN : ByteOrder.BIG_ENDIAN).asFloatBuffer();
        float[] scale = new Matrix4f().scaling(2).get(new float[16]);
        for (int i = 0; i < 16; i++) swapped.put(i, scale[i]);
        GlState1165.multMatrix(swapped);

        DoubleBuffer doubles = DoubleBuffer.allocate(16);
        double[] d = new double[16];
        float[] t = new Matrix4f().translation(0, 0, 5).get(new float[16]);
        for (int i = 0; i < 16; i++) d[i] = t[i];
        doubles.put(d).flip();
        RawGl1165.glMultMatrixd(doubles);

        // translate (1, 2, 3), scale 2, translate (0, 0, 5): the origin lands at (1, 2, 13)
        Vector3f o = texture().transformPosition(new Vector3f());
        assertEquals(1F, o.x, 1e-5F);
        assertEquals(2F, o.y, 1e-5F);
        assertEquals(13F, o.z, 1e-5F);
    }
}
