package org.kylebeep.legacyconnector.v1_19_2.migrate;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix4f;

/**
 * Font internals of Minecraft 1.16-1.19.2 that mods reached through their own access transformers (forward stage C, {@code forward/1.19.2/mc-calls.tsv}):
 * <ul>
 *   <li>the {@code boolean seeThrough} of {@code Font.renderText}, {@code Font.StringRenderOutput} and {@code BakedGlyph.renderType} became a
 *       {@code Font.DisplayMode} in 1.19.3 ({@link #displayMode}, an {@code =args} token; the layer's access transformer opens the 1.21.1 members);</li>
 *   <li>{@code Font.drawInternal(text, x, y, color, matrix, shadow[, mirror])}, gone in 1.19.3: drew the text at once into a buffer of its own, with
 *       normal display, no background and full light, and answered the end x.</li>
 * </ul>
 */
public final class Fonts1192 {
    private Fonts1192() {}

    /** {@code =args} token: the old see-through flag as the display mode that replaced it. */
    public static Font.DisplayMode displayMode(boolean seeThrough) {
        return seeThrough ? Font.DisplayMode.SEE_THROUGH : Font.DisplayMode.NORMAL;
    }

    private static ByteBufferBuilder buffer;

    private static MultiBufferSource.BufferSource immediate() {
        ByteBufferBuilder b = buffer;
        if (b == null) buffer = b = new ByteBufferBuilder(1536);
        return MultiBufferSource.immediate(b);
    }

    /** {@code Font.drawInternal(text, x, y, color, matrix, dropShadow, mirror)}: 0 for no text, as before. */
    public static int drawInternal(Font font, String text, float x, float y, int color, Matrix4f matrix, boolean dropShadow, boolean mirror) {
        if (text == null) return 0;
        MultiBufferSource.BufferSource source = immediate();
        int end = font.drawInBatch(text, x, y, color, dropShadow, matrix, source, Font.DisplayMode.NORMAL, 0, 15728880, mirror);
        float[] aside = org.kylebeep.legacyconnector.v1_16_5.migrate.Render1165.beginVertexColor();
        source.endBatch();
        org.kylebeep.legacyconnector.v1_16_5.migrate.Render1165.endVertexColor(aside);
        return end;
    }

    /** {@code Font.drawInternal(text, x, y, color, matrix, dropShadow)} for a formatted sequence. */
    public static int drawInternal(Font font, FormattedCharSequence text, float x, float y, int color, Matrix4f matrix, boolean dropShadow) {
        MultiBufferSource.BufferSource source = immediate();
        int end = font.drawInBatch(text, x, y, color, dropShadow, matrix, source, Font.DisplayMode.NORMAL, 0, 15728880);
        float[] aside = org.kylebeep.legacyconnector.v1_16_5.migrate.Render1165.beginVertexColor();
        source.endBatch();
        org.kylebeep.legacyconnector.v1_16_5.migrate.Render1165.endVertexColor(aside);
        return end;
    }
}
