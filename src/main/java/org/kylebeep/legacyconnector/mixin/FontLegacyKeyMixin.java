package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix4f;
import org.kylebeep.legacyconnector.v1_7_10.bridge.LegacyText;
import org.kylebeep.legacyconnector.v1_7_10.client.LegacyFontLines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Text whose legacy string names a mod's own font (a DragonAPI font key) in that font wherever the game draws it: over the hotbar, in the block
 * tooltip, in chat. 1.7.10 drew all of it with {@code mc.fontRenderer}, which such a mod had replaced. Only a flag test until such a text exists.
 */
@Mixin(Font.class)
public abstract class FontLegacyKeyMixin {
    @Inject(method = "drawInBatch(Lnet/minecraft/util/FormattedCharSequence;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)I",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$keyedText(FormattedCharSequence text, float x, float y, int color, boolean shadow, Matrix4f matrix, MultiBufferSource buffer,
            Font.DisplayMode mode, int background, int light, CallbackInfoReturnable<Integer> cir) {
        if (!LegacyText.fontKeysMade()) return;
        Integer end = LegacyFontLines.draw((Font) (Object) this, text, x, y, color, shadow, matrix, buffer, mode, background, light);
        if (end != null) cir.setReturnValue(end);
    }

    @Inject(method = "width(Lnet/minecraft/util/FormattedCharSequence;)I", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$keyedWidth(FormattedCharSequence text, CallbackInfoReturnable<Integer> cir) {
        if (!LegacyText.fontKeysMade()) return;
        Integer width = LegacyFontLines.width((Font) (Object) this, text);
        if (width != null) cir.setReturnValue(width);
    }

    @Inject(method = "width(Lnet/minecraft/network/chat/FormattedText;)I", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$keyedWidth(FormattedText text, CallbackInfoReturnable<Integer> cir) {
        if (!LegacyText.fontKeysMade() || LegacyText.fontKeyText(text) == null) return;
        Integer width = LegacyFontLines.width((Font) (Object) this, net.minecraft.locale.Language.getInstance().getVisualOrder(text));
        if (width != null) cir.setReturnValue(width);
    }
}
