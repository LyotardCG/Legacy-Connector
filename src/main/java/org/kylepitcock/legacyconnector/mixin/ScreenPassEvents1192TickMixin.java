package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Overlay;
import net.minecraft.client.gui.screens.Screen;
import org.kylepitcock.legacyconnector.v1_16_5.client.ScreenFields1165;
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
@Mixin(Minecraft.class)
public abstract class ScreenPassEvents1192TickMixin {
    @Shadow public Screen screen;
    @Shadow protected int missTime;
    @Shadow private Overlay overlay;

    @Shadow
    private void handleKeybinds() {
        throw new AssertionError();
    }

    /** 1.19.2's tick handled key bindings when no screen was open or the open one passed events; 1.21.1 only without a screen. */
    @Inject(method = "tick", at = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/util/profiling/ProfilerFiller;popPush(Ljava/lang/String;)V",
            args = "ldc=gameRenderer"))
    private void legacyconnector$passEvents(CallbackInfo ci) {
        if (this.overlay != null || this.screen == null || !ScreenFields1165.passEvents(this.screen)) return;
        this.handleKeybinds();
        if (this.missTime > 0) this.missTime--;
    }
}
