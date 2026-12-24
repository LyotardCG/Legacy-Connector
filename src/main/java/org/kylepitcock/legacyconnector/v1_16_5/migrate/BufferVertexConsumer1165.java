package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import net.minecraft.util.Mth;

/**
 * 1.16's {@code IVertexConsumer} (Mojang: {@code BufferVertexConsumer}; 1.21 dropped it with the old {@code BufferBuilder}): a vertex consumer that
 * writes each element of its format in turn through {@link #putByte}, {@link #putShort} and {@link #putFloat}, then moves on with
 * {@link #nextElement()}. Mods implement it for their own buffers (copies of 1.16's builder) or wrap one; the defaults are 1.16's, under 1.21.1's
 * names of the vertex calls.
 */
public interface BufferVertexConsumer1165 extends VertexConsumer {
    VertexFormatElement currentElement();

    void nextElement();

    void putByte(int index, byte value);

    void putShort(int index, short value);

    void putFloat(int index, float value);

    @Override
    default VertexConsumer addVertex(float x, float y, float z) {
        if (currentElement().type() != VertexFormatElement.Type.FLOAT) throw new IllegalStateException();
        putFloat(0, x);
        putFloat(4, y);
        putFloat(8, z);
        nextElement();
        return this;
    }

    @Override
    default VertexConsumer setColor(int red, int green, int blue, int alpha) {
        return color(red, green, blue, alpha);
    }

    /**
     * 1.16's {@code color(r, g, b, a)} under its 1.16 name: a buffer that overrides the color call reaches this default with a super call of that
     * name, which the translation keeps.
     */
    default VertexConsumer color(int red, int green, int blue, int alpha) {
        VertexFormatElement element = currentElement();
        if (element.usage() != VertexFormatElement.Usage.COLOR) return this;
        if (element.type() != VertexFormatElement.Type.UBYTE) throw new IllegalStateException();
        putByte(0, (byte) red);
        putByte(1, (byte) green);
        putByte(2, (byte) blue);
        putByte(3, (byte) alpha);
        nextElement();
        return this;
    }

    @Override
    default VertexConsumer setUv(float u, float v) {
        VertexFormatElement element = currentElement();
        if (element.usage() != VertexFormatElement.Usage.UV || element.index() != 0) return this;
        if (element.type() != VertexFormatElement.Type.FLOAT) throw new IllegalStateException();
        putFloat(0, u);
        putFloat(4, v);
        nextElement();
        return this;
    }

    @Override
    default VertexConsumer setUv1(int u, int v) {
        return uvShort((short) u, (short) v, 1);
    }

    @Override
    default VertexConsumer setUv2(int u, int v) {
        return uvShort((short) u, (short) v, 2);
    }

    /** 1.16's {@code uvShort(u, v, index)}: the overlay (1) or light (2) coordinates, when the current element is that one. */
    default VertexConsumer uvShort(short u, short v, int index) {
        VertexFormatElement element = currentElement();
        if (element.usage() != VertexFormatElement.Usage.UV || element.index() != index) return this;
        if (element.type() != VertexFormatElement.Type.SHORT) throw new IllegalStateException();
        putShort(0, u);
        putShort(2, v);
        nextElement();
        return this;
    }

    @Override
    default VertexConsumer setNormal(float x, float y, float z) {
        VertexFormatElement element = currentElement();
        if (element.usage() != VertexFormatElement.Usage.NORMAL) return this;
        if (element.type() != VertexFormatElement.Type.BYTE) throw new IllegalStateException();
        putByte(0, normalIntValue(x));
        putByte(1, normalIntValue(y));
        putByte(2, normalIntValue(z));
        nextElement();
        return this;
    }

    /** 1.16's packing of a normal component into a signed byte. */
    static byte normalIntValue(float value) {
        return (byte) ((int) (Mth.clamp(value, -1.0F, 1.0F) * 127.0F) & 255);
    }
}
