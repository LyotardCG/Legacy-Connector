package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.DoubleBuffer;
import java.nio.ShortBuffer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The element types LWJGL 2's pointer calls took besides floats: doubles, shorts and signed bytes. What is drawn with them needs a client. */
class ClientArraysPointers1710Test {
    private static final int BYTE = 5120, SHORT = 5122, DOUBLE = 5130;
    private static final int[] ARRAYS = {ClientArrays.VERTEX_ARRAY, ClientArrays.TEXTURE_COORD_ARRAY, ClientArrays.NORMAL_ARRAY};

    @BeforeEach
    void enable() {
        for (int array : ARRAYS) ClientArrays.enable(array, true);
    }

    @AfterEach
    void disable() {
        for (int array : ARRAYS) ClientArrays.enable(array, false);
    }

    @Test
    void doublesAreReadWithTheirOwnWidth() {
        DoubleBuffer data = DoubleBuffer.wrap(new double[] {0, 1.5, -2.25, 3, 4, 5});
        ClientArrays.setPointer(ClientArrays.VERTEX_ARRAY, 3, DOUBLE, 0, data);
        assertEquals(1.5F, ClientArrays.arrayValue(ClientArrays.VERTEX_ARRAY, 0, 1));
        assertEquals(-2.25F, ClientArrays.arrayValue(ClientArrays.VERTEX_ARRAY, 0, 2));
        assertEquals(4.0F, ClientArrays.arrayValue(ClientArrays.VERTEX_ARRAY, 1, 1));
        data.position(3); // the array starts at the buffer's position
        ClientArrays.setPointer(ClientArrays.VERTEX_ARRAY, 3, DOUBLE, 0, data);
        assertEquals(3.0F, ClientArrays.arrayValue(ClientArrays.VERTEX_ARRAY, 0, 0));
        assertEquals(3, data.position(), "the caller's buffer is left as it was");
    }

    @Test
    void shortsArePlainInCoordinates() {
        ClientArrays.setPointer(ClientArrays.TEXTURE_COORD_ARRAY, 2, SHORT, 0, ShortBuffer.wrap(new short[] {1, 2, -3, 4}));
        assertEquals(-3.0F, ClientArrays.arrayValue(ClientArrays.TEXTURE_COORD_ARRAY, 1, 0));
    }

    @Test
    void wholeNumbersOfNormalsAreFractions() {
        ByteBuffer bytes = ByteBuffer.allocate(8).order(ByteOrder.nativeOrder()).put(new byte[] {127, 0, -128, 0, 0, 127, 0, 0}).flip();
        ClientArrays.setPointer(ClientArrays.NORMAL_ARRAY, 3, BYTE, 4, bytes);
        assertEquals(1.0F, ClientArrays.arrayValue(ClientArrays.NORMAL_ARRAY, 0, 0));
        assertEquals(-1.0F, ClientArrays.arrayValue(ClientArrays.NORMAL_ARRAY, 0, 2));
        assertEquals(1.0F, ClientArrays.arrayValue(ClientArrays.NORMAL_ARRAY, 1, 1));
    }
}
