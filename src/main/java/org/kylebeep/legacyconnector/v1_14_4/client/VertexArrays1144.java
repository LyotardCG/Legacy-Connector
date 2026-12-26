package org.kylebeep.legacyconnector.v1_14_4.client;

import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import java.nio.ByteBuffer;
import org.kylebeep.legacyconnector.v1_16_5.client.ClientArrays1165;
import org.lwjgl.opengl.GL20;

/**
 * Forge 28's {@code usage.preDraw(format, element, stride, buffer)} and {@code postDraw}: they pointed GL's vertex arrays at one element of a finished
 * buffer and switched them off again, around a mod's own {@code drawArrays}. As in {@code ForgeHooksClient}, on the layer's client arrays
 * ({@link ClientArrays1165}), whose texture units are 1.21.1's element numbers (the light map is unit 2, 1 in 1.14).
 */
public final class VertexArrays1144 {
    private static final int GL_TEXTURE0 = 0x84C0;

    private VertexArrays1144() {}

    public static void preDraw(VertexFormatElement.Usage usage, VertexFormat format, int element, int stride, ByteBuffer buffer) {
        VertexFormatElement e = format.getElements().get(element);
        int count = e.count(), type = e.type().glType();
        buffer.position(format.getOffset(e));
        switch (usage) {
            case POSITION -> {
                ClientArrays1165.glVertexPointer(count, type, stride, buffer);
                ClientArrays1165.glEnableClientState(ClientArrays1165.GL_VERTEX_ARRAY);
            }
            case NORMAL -> {
                if (count != 3) throw new IllegalArgumentException("Normal attribute should have the size 3: " + e);
                ClientArrays1165.glNormalPointer(type, stride, buffer);
                ClientArrays1165.glEnableClientState(ClientArrays1165.GL_NORMAL_ARRAY);
            }
            case COLOR -> {
                ClientArrays1165.glColorPointer(count, type, stride, buffer);
                ClientArrays1165.glEnableClientState(ClientArrays1165.GL_COLOR_ARRAY);
            }
            case UV -> {
                ClientArrays1165.glClientActiveTexture(GL_TEXTURE0 + e.index());
                ClientArrays1165.glTexCoordPointer(count, type, stride, buffer);
                ClientArrays1165.glEnableClientState(ClientArrays1165.GL_TEXTURE_COORD_ARRAY);
                ClientArrays1165.glClientActiveTexture(GL_TEXTURE0);
            }
            case GENERIC -> {
                GL20.glEnableVertexAttribArray(e.index());
                GL20.glVertexAttribPointer(e.index(), count, type, false, stride, buffer);
            }
        }
    }

    public static void postDraw(VertexFormatElement.Usage usage, VertexFormat format, int element, int stride, ByteBuffer buffer) {
        VertexFormatElement e = format.getElements().get(element);
        switch (usage) {
            case POSITION -> ClientArrays1165.glDisableClientState(ClientArrays1165.GL_VERTEX_ARRAY);
            case NORMAL -> ClientArrays1165.glDisableClientState(ClientArrays1165.GL_NORMAL_ARRAY);
            case COLOR -> ClientArrays1165.glDisableClientState(ClientArrays1165.GL_COLOR_ARRAY);
            case UV -> {
                ClientArrays1165.glClientActiveTexture(GL_TEXTURE0 + e.index());
                ClientArrays1165.glDisableClientState(ClientArrays1165.GL_TEXTURE_COORD_ARRAY);
                ClientArrays1165.glClientActiveTexture(GL_TEXTURE0);
            }
            case GENERIC -> GL20.glDisableVertexAttribArray(e.index());
        }
    }
}
