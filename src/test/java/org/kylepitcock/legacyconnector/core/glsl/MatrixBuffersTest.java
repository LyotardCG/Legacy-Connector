package org.kylepitcock.legacyconnector.core.glsl;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;
import org.joml.Matrix4f;
import org.junit.jupiter.api.Test;

/**
 * Legacy mods pass any buffer to the emulated matrix calls; JOML's fast path assumes a direct buffer in native byte order and wrote a heap
 * buffer's matrix to absolute address 16 (the JVM died breaking a multiblock whose renderer read the model-view into one).
 */
class MatrixBuffersTest {
    private static final Matrix4f M = new Matrix4f().translation(1, 2, 3).rotateY(0.5F).scale(2.0F);

    private static void assertMatrix(Matrix4f expected, Matrix4f actual) {
        float[] e = expected.get(new float[16]);
        float[] a = actual.get(new float[16]);
        for (int i = 0; i < 16; i++) assertEquals(e[i], a[i], 1e-6F, "element " + i);
    }

    @Test
    void aHeapBufferTakesAndGivesTheMatrixAtItsPosition() {
        FloatBuffer heap = FloatBuffer.allocate(20);
        heap.position(2);
        MatrixBuffers.put(M, heap);
        assertEquals(2, heap.position(), "the position stays");
        assertEquals(M.m30(), heap.get(2 + 12));
        assertMatrix(M, MatrixBuffers.read(heap));
    }

    @Test
    void aDirectBufferInTheOtherByteOrderReadsTheSameValues() {
        ByteOrder other = ByteOrder.nativeOrder() == ByteOrder.BIG_ENDIAN ? ByteOrder.LITTLE_ENDIAN : ByteOrder.BIG_ENDIAN;
        FloatBuffer swapped = ByteBuffer.allocateDirect(64).order(other).asFloatBuffer();
        MatrixBuffers.put(M, swapped);
        assertEquals(M.m30(), swapped.get(12));
        assertMatrix(M, MatrixBuffers.read(swapped));
    }

    @Test
    void aNativeDirectBufferAndADoubleBufferRoundTrip() {
        FloatBuffer direct = ByteBuffer.allocateDirect(64).order(ByteOrder.nativeOrder()).asFloatBuffer();
        MatrixBuffers.put(M, direct);
        assertMatrix(M, MatrixBuffers.read(direct));
        DoubleBuffer heap = DoubleBuffer.allocate(16);
        float[] a = M.get(new float[16]);
        for (int i = 0; i < 16; i++) heap.put(i, a[i]);
        assertMatrix(M, MatrixBuffers.read(heap));
    }
}
