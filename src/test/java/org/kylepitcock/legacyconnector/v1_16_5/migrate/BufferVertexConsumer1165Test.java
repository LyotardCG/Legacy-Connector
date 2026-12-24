package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;
import org.junit.jupiter.api.Test;

/** 1.16's element-by-element vertex writer (IVertexConsumer) under 1.21.1's vertex calls. */
class BufferVertexConsumer1165Test {
    /** A 1.16-style buffer: writes the elements of POSITION_COLOR_NORMAL into bytes, one element after the other. */
    static final class Buffer implements BufferVertexConsumer1165 {
        final ByteBuffer bytes = ByteBuffer.allocate(64).order(ByteOrder.nativeOrder());
        final List<VertexFormatElement> elements = DefaultVertexFormat.POSITION_COLOR_NORMAL.getElements();
        int element;
        int offset;

        @Override public VertexFormatElement currentElement() { return elements.get(element); }
        @Override public void nextElement() { offset += currentElement().byteSize(); element = (element + 1) % elements.size(); }
        @Override public void putByte(int index, byte value) { bytes.put(offset + index, value); }
        @Override public void putShort(int index, short value) { bytes.putShort(offset + index, value); }
        @Override public void putFloat(int index, float value) { bytes.putFloat(offset + index, value); }
    }

    @Test
    void theElementWriterWritesEachElementOfItsFormatInTurn() {
        Buffer b = new Buffer();
        b.addVertex(1.0F, 2.0F, 3.0F).setColor(10, 20, 30, 40).setUv(9.0F, 9.0F).setNormal(0.0F, 1.0F, -1.0F);
        assertEquals(1.0F, b.bytes.getFloat(0));
        assertEquals(3.0F, b.bytes.getFloat(8));
        assertArrayEquals(new byte[] {10, 20, 30, 40}, new byte[] {b.bytes.get(12), b.bytes.get(13), b.bytes.get(14), b.bytes.get(15)});
        // no UV element in the format: skipped, as 1.16 did
        assertArrayEquals(new byte[] {0, 127, -127}, new byte[] {b.bytes.get(16), b.bytes.get(17), b.bytes.get(18)});
    }
}
