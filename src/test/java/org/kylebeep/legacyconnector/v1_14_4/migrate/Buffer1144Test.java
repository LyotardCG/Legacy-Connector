package org.kylebeep.legacyconnector.v1_14_4.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import java.nio.ByteBuffer;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_18_2.migrate.Render1182;
import org.kylebeep.legacyconnector.v1_20_1.migrate.CompatBufferBuilder;

/** 1.14.4's buffer builder and vertex format habits on today's classes, without a window. */
class Buffer1144Test {
    private static void vertex(CompatBufferBuilder b, float x) {
        Buffer1144.vertex(b, x, 0, 0);
        Buffer1144.color(b, 255, 255, 255, 255);
        Buffer1144.uv(b, 0, 0);
        Buffer1144.uv2(b, 0, 0);
        Buffer1144.endVertex(b);
    }

    @Test
    void aBlockVertexWithoutANormalIsComplete() {
        CompatBufferBuilder b = new CompatBufferBuilder(1024);
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.BLOCK);
        Buffer1144.offset(b, 10, 0, 0);
        for (int i = 0; i < 4; i++) vertex(b, i);
        Buffer1144.offset(b, 0, 0, 0);
        Render1182.end(b);
        ByteBuffer bytes = Buffer1144.getBuffer(b);
        assertEquals(4 * DefaultVertexFormat.BLOCK.getVertexSize(), bytes.remaining());
        assertEquals(11.0F, bytes.getFloat(DefaultVertexFormat.BLOCK.getVertexSize()));
        assertEquals(127, bytes.get(DefaultVertexFormat.BLOCK.getOffset(VertexFormatElement.NORMAL) + 1));
    }

    @Test
    void theBytesOutliveClear() {
        CompatBufferBuilder b = new CompatBufferBuilder(1024);
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.BLOCK);
        for (int i = 0; i < 4; i++) vertex(b, i);
        Render1182.end(b);
        Buffer1144.clear(b);
        ByteBuffer bytes = Buffer1144.getBuffer(b);
        assertEquals(4 * DefaultVertexFormat.BLOCK.getVertexSize(), bytes.remaining());
        assertSame(bytes, Buffer1144.getBuffer(b));
    }

    @Test
    void rawBlockQuadsOfSevenInts() {
        CompatBufferBuilder b = new CompatBufferBuilder(1024);
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.BLOCK);
        int[] quad = new int[28];
        for (int v = 0; v < 4; v++) {
            quad[v * 7] = Float.floatToRawIntBits(v == 1 || v == 2 ? 1 : 0);
            quad[v * 7 + 2] = Float.floatToRawIntBits(v > 1 ? 1 : 0);
            quad[v * 7 + 3] = -1;
        }
        Buffer1144.offset(b, 0, 5, 0);
        Buffer1144.putBulkData(b, quad);
        Render1182.end(b);
        ByteBuffer bytes = Buffer1144.getBuffer(b);
        assertEquals(4 * DefaultVertexFormat.BLOCK.getVertexSize(), bytes.remaining());
        assertEquals(5.0F, bytes.getFloat(4));
    }

    @Test
    void aFormatGrowsInPlaceAndIsKnown() {
        VertexFormat format = Vf1144.create();
        assertSame(format, Vf1144.addElement(format, VertexFormatElement.POSITION));
        Vf1144.addElement(format, VertexFormatElement.COLOR);
        assertEquals(2, format.getElements().size());
        assertEquals(DefaultVertexFormat.POSITION_COLOR.getVertexSize(), format.getVertexSize());
        assertSame(DefaultVertexFormat.POSITION_COLOR, Vf1144.known(format));
        VertexFormat copy = Vf1144.create(DefaultVertexFormat.POSITION);
        Vf1144.addElement(copy, VertexFormatElement.UV0);
        assertEquals(1, DefaultVertexFormat.POSITION.getElements().size());
        assertSame(DefaultVertexFormat.POSITION_TEX, Vf1144.known(copy));
    }

    @Test
    void octavesEndAtZero() {
        assertEquals(java.util.List.of(-3, -2, -1, 0), Misc1144.octaves(4));
    }

    @Test
    void brightnessAsLight() {
        assertEquals(0xF000F0, Draw1144.light(1.0F));
        assertEquals(0, Draw1144.light(0.0F));
    }
}
