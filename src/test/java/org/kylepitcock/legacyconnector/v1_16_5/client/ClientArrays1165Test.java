package org.kylepitcock.legacyconnector.v1_16_5.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;
import org.junit.jupiter.api.Test;

/** GL 1.x client-side arrays (ClientArrays1165): what a raw draw of them is turned into. */
class ClientArrays1165Test {
    @Test
    void quadsBecomeTwoTrianglesEach() {
        // as 1.21.1's quad index buffer: 0 1 2, 2 3 0; a partial quad at the end is dropped, as GL drew none of it
        assertArrayEquals(new int[] {4, 5, 6, 6, 7, 4, 8, 9, 10, 10, 11, 8}, ClientArrays1165.quadsAsTriangles(new int[] {4, 5, 6, 7, 8, 9, 10, 11, 12}));
    }

    @Test
    void modesTheCoreProfileLacks() {
        assertEquals(0x0004, ClientArrays1165.coreMode(ClientArrays1165.GL_QUADS));
        assertEquals(0x0005, ClientArrays1165.coreMode(ClientArrays1165.GL_QUAD_STRIP));
        assertEquals(0x0006, ClientArrays1165.coreMode(ClientArrays1165.GL_POLYGON));
        assertEquals(0x0001, ClientArrays1165.coreMode(0x0001));
    }

    /** The game's own format when one has exactly the arrays on (its attribute order is the program's), else the entity order. */
    @Test
    void formatOfTheArraysOn() {
        assertSame(DefaultVertexFormat.POSITION_TEX_COLOR, ClientArrays1165.formatOf(List.of("Position", "Color", "UV0")));
        assertSame(DefaultVertexFormat.POSITION, ClientArrays1165.formatOf(List.of("Position")));
        assertSame(DefaultVertexFormat.NEW_ENTITY, ClientArrays1165.formatOf(List.of("Position", "Color", "UV0", "UV1", "UV2", "Normal")));
        VertexFormat custom = ClientArrays1165.formatOf(List.of("Position", "UV0", "Normal"));
        assertEquals(List.of("Position", "UV0", "Normal"), custom.getElementAttributeNames());
    }

    @Test
    void indicesOfEachType() {
        ByteBuffer b = ByteBuffer.allocate(12).order(ByteOrder.nativeOrder());
        b.putShort(0, (short) 3).putShort(2, (short) 0xFFFE).putShort(4, (short) 7);
        assertArrayEquals(new int[] {3, 0xFFFE, 7}, ClientArrays1165.readIndices(b, 3, 0x1403));
        b.putInt(0, 70000).putInt(4, 2);
        assertArrayEquals(new int[] {70000, 2}, ClientArrays1165.readIndices(b, 2, 0x1405));
        b.put(0, (byte) 200);
        assertArrayEquals(new int[] {200}, ClientArrays1165.readIndices(b, 1, 0x1401));
    }

    /** A stride of 0 means tightly packed; a pointer counts only while on and pointing somewhere. */
    @Test
    void pointerStrideAndUse() {
        ClientArrays1165.Pointer p = new ClientArrays1165.Pointer();
        p.set(3, 0x1406, 0, 64L, 5);
        assertEquals(12, p.stride());
        assertFalse(p.usable());
        p.enabled = true;
        assertEquals(64L, p.offset);
        assertEquals(5, p.buffer);
        p.set(4, 0x1401, 0, 0L, 0);
        assertEquals(4, p.stride());
        assertFalse(p.usable(), "client memory at address 0: nothing to read");
    }

    /** A mod's vertex array object keeps the pointers set with it bound, though it cleared the arrays after binding 0 (GL 3.0's rule). */
    @Test
    void arraysAreStateOfTheBoundVertexArrayObject() {
        try {
            ClientArrays1165.switchObject(41);
            ClientArrays1165.VERTEX.set(3, 0x1406, 36, 0L, 7);
            ClientArrays1165.VERTEX.enabled = true;
            ClientArrays1165.switchObject(0);
            assertFalse(ClientArrays1165.active(), "object 0 has no arrays of its own");
            ClientArrays1165.VERTEX.enabled = false; // the mod's clearBufferState with 0 bound
            ClientArrays1165.switchObject(41);
            org.junit.jupiter.api.Assertions.assertTrue(ClientArrays1165.active());
            assertEquals(7, ClientArrays1165.VERTEX.buffer);
            assertEquals(36, ClientArrays1165.VERTEX.stride);
        } finally {
            ClientArrays1165.switchObject(0);
            ClientArrays1165.VERTEX.enabled = false;
        }
    }
}
