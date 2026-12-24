package org.kylepitcock.legacyconnector.mixin;

import java.util.Locale;
import net.minecraft.network.chat.TextColor;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A legacy colour keeps its whole int for mods that read the alpha back ({@link TextColorValueAccess}), but text is written with the colour's
 * 24 bits: 1.21.1 reads a colour only up to {@code #FFFFFF}, and a chat message carrying {@code #AARRGGBB} disconnected the player (a single-player
 * game of 1.19.2 never wrote the message, its local connection passed the objects). The game's own colours have no high byte and are written as before.
 */
@Mixin(TextColor.class)
public abstract class TextColorSerializedRgbMixin {
    @Shadow @Final private int value;

    @Inject(method = "formatValue", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$rgbOnly(CallbackInfoReturnable<String> cir) {
        if ((value & 0xFF000000) != 0) cir.setReturnValue(String.format(Locale.ROOT, "#%06X", value & 0xFFFFFF));
    }
}
