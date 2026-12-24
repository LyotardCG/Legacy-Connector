package org.kylepitcock.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.ByteBuffer;
import org.junit.jupiter.api.Test;

/** Only the vertex and index arrays are kept in memory; data for other buffer targets (pixel unpack, ...) goes to the real buffer bound there. */
class ClientArraysTargetTest {
    private static final int GL_PIXEL_UNPACK_BUFFER = 0x88EC, GL_PIXEL_PACK_BUFFER = 0x88EB;

    @Test
    void onlyVertexAndIndexArraysAreEmulatedTargets() {
        assertTrue(ClientArrays.emulatedTarget(ClientArrays.GL_ARRAY_BUFFER));
        assertTrue(ClientArrays.emulatedTarget(ClientArrays.GL_ELEMENT_ARRAY_BUFFER));
        assertFalse(ClientArrays.emulatedTarget(GL_PIXEL_UNPACK_BUFFER));
        assertFalse(ClientArrays.emulatedTarget(GL_PIXEL_PACK_BUFFER));
    }

    @Test
    void pixelBufferDataIsNotWrittenIntoTheBoundVertexArray() {
        int array = ClientArrays.genBuffer();
        try {
            ClientArrays.bind(ClientArrays.GL_ARRAY_BUFFER, array);
            ByteBuffer pixels = ByteBuffer.allocate(16);
            assertFalse(ClientArrays.data(GL_PIXEL_UNPACK_BUFFER, pixels));
            assertFalse(ClientArrays.dataSize(GL_PIXEL_UNPACK_BUFFER, 64));
            assertEquals(0, ClientArrays.contents(array).capacity());
            assertNull(ClientArrays.boundData(GL_PIXEL_UNPACK_BUFFER));
            // the array itself still takes its data
            assertTrue(ClientArrays.dataSize(ClientArrays.GL_ARRAY_BUFFER, 32));
            assertNotNull(ClientArrays.boundData(ClientArrays.GL_ARRAY_BUFFER));
            assertEquals(32, ClientArrays.contents(array).capacity());
        } finally {
            ClientArrays.bind(ClientArrays.GL_ARRAY_BUFFER, 0);
            ClientArrays.deleteBuffer(array);
        }
    }
}
