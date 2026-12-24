package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.kylepitcock.legacyconnector.v1_16_5.client.ScreenFields1165;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.16.5-1.19.2's {@code Screen.passEvents}: a screen that set it let key presses, mouse buttons and the tick's key binding handling reach the game
 * while it was open (hotbar keys, mod key bindings; in-game keys still read as up while a screen is open, by the key conflict context).
 * 1.19.4 removed the field; translated mods' writes are kept per screen ({@code ScreenFields1165}), and ScreenPassEvents1192Key/Mouse/TickMixin act on
 * them as 1.19.2 did. Screens that never set it are unchanged.
 */
@Mixin(MouseHandler.class)
public abstract class ScreenPassEvents1192MouseMixin {
    @Shadow @Final private Minecraft minecraft;

    /** 1.19.2's onPress set the button's mappings when no screen was open or the open one passed events (and did not consume the click). */
    @Inject(method = "onPress", at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/client/ClientHooks;onMouseButtonPost(III)V"))
    private void legacyconnector$passEvents(long window, int button, int action, int modifiers, CallbackInfo ci, @Local boolean[] handled) {
        if (handled[0] || this.minecraft.getOverlay() != null || this.minecraft.player == null || this.minecraft.screen == null
                || !ScreenFields1165.passEvents(this.minecraft.screen)) return;
        InputConstants.Key k = InputConstants.Type.MOUSE.getOrCreate(button);
        boolean pressed = action == 1;
        KeyMapping.set(k, pressed);
        if (pressed) KeyMapping.click(k);
    }
}
