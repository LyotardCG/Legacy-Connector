package org.kylebeep.legacyconnector.v1_7_10.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.kylebeep.legacyconnector.core.FontRuns;
import org.kylebeep.legacyconnector.mixin.FontAccess;

/**
 * A modern font that draws and measures through a mod's 1.7.10 font renderer: the font Forge's {@code Item.getFontRenderer} gave a stack
 * for its tooltip and count. Styled text is handed over as the {@code §} codes legacy renderers read ({@link FontRuns}); line breaking stays the game's.
 */
public final class LegacyFont1710 extends Font {
    private static final Map<legacyconnector.v1_7_10.net.minecraft.client.gui.FontRenderer, LegacyFont1710> FONTS = new WeakHashMap<>();
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("LegacyConnector/Fonts");
    private static final java.util.Set<Class<?>> FAILED = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private static boolean warned;

    private final legacyconnector.v1_7_10.net.minecraft.client.gui.FontRenderer legacy;

    private LegacyFont1710(Font game, legacyconnector.v1_7_10.net.minecraft.client.gui.FontRenderer legacy) {
        super(((FontAccess) game).legacyconnector$fonts(), false);
        this.legacy = legacy;
    }

    /** The font of a hosted 1.7.10 item's stack, or null when the item draws in the game's font. */
    public static Font forItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        var legacy = legacyconnector.v1_7_10.net.minecraft.item.ItemStack.mcc$wrap(stack);
        var item = legacy == null ? null : legacy.getItem();
        if (item == null || !org.kylebeep.legacyconnector.v1_7_10.entity.LegacyHosts.overrides(item.getClass(), "getFontRenderer",
                legacyconnector.v1_7_10.net.minecraft.item.ItemStack.class)) return null;
        try {
            return of(item.getFontRenderer(legacy));
        } catch (RuntimeException | LinkageError e) {
            if (FAILED.add(item.getClass())) LOG.warn("getFontRenderer of {} failed; its text is drawn in the game font", item.getClass().getName(), e);
            return null;
        }
    }

    /** The modern font for a legacy renderer; null for none or the game's own, which the game's font already is. */
    public static Font of(legacyconnector.v1_7_10.net.minecraft.client.gui.FontRenderer renderer) {
        if (renderer == null || renderer == legacyconnector.v1_7_10.net.minecraft.client.gui.FontRenderer.INSTANCE) return null;
        Font game = Minecraft.getInstance().font;
        if (game == null) return null;
        synchronized (FONTS) {
            return FONTS.computeIfAbsent(renderer, r -> new LegacyFont1710(game, r));
        }
    }

    /** The legacy renderer behind this font. */
    public legacyconnector.v1_7_10.net.minecraft.client.gui.FontRenderer legacy() {
        return legacy;
    }

    @Override
    public int drawInBatch(String text, float x, float y, int color, boolean dropShadow, Matrix4f matrix, MultiBufferSource buffer, DisplayMode mode,
            int backgroundColor, int light, boolean bidirectional) {
        Integer end = draw(List.of(new FontRuns.Run(text, null)), x, y, color, dropShadow, matrix, buffer, light);
        return end != null ? end : super.drawInBatch(text, x, y, color, dropShadow, matrix, buffer, mode, backgroundColor, light, bidirectional);
    }

    @Override
    public int drawInBatch(FormattedCharSequence text, float x, float y, int color, boolean dropShadow, Matrix4f matrix, MultiBufferSource buffer,
            DisplayMode mode, int backgroundColor, int light) {
        Integer end = draw(FontRuns.of(text), x, y, color, dropShadow, matrix, buffer, light);
        return end != null ? end : super.drawInBatch(text, x, y, color, dropShadow, matrix, buffer, mode, backgroundColor, light);
    }

    /** The end of the drawn text, or null when the legacy renderer failed. */
    Integer draw(List<FontRuns.Run> runs, float x, float y, int color, boolean dropShadow, Matrix4f matrix, MultiBufferSource buffer, int light) {
        PoseStack pose = new PoseStack();
        pose.last().pose().set(matrix);
        RenderContext.beginWorld(pose, buffer, light, OverlayTexture.NO_OVERLAY);
        try {
            // a colour without a code (0xFF8000) is the colour argument of its own run; the renderer knows no other way to be told
            int pen = Math.round(x);
            int end = pen;
            for (FontRuns.Run run : runs) {
                end = legacy.drawString(run.text(), pen, Math.round(y), run.color(color), dropShadow);
                pen += legacy.getStringWidth(run.text());
            }
            return end;
        } catch (RuntimeException | LinkageError e) {
            warn(e);
            return null;
        } finally {
            RenderContext.end();
        }
    }

    @Override
    public int width(String text) {
        return measure(text);
    }

    @Override
    public int width(FormattedText text) {
        return measure(FontRuns.text(text));
    }

    @Override
    public int width(FormattedCharSequence text) {
        return measure(FontRuns.text(text));
    }

    int measure(List<FontRuns.Run> runs) {
        int width = 0;
        for (FontRuns.Run run : runs) width += measure(run.text());
        return width;
    }

    private int measure(String text) {
        try {
            return legacy.getStringWidth(text);
        } catch (RuntimeException | LinkageError e) {
            warn(e);
            return super.width(text);
        }
    }

    private void warn(Throwable e) {
        if (warned) return;
        warned = true;
        LOG.warn("A legacy item font ({}) failed; drawing that text in the game font", legacy.getClass().getName(), e);
    }
}
