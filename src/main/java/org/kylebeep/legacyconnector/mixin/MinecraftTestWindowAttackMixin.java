package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.Minecraft;
import org.kylebeep.legacyconnector.v1_7_10.client.TestWindow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The game mines only while the mouse is grabbed, which an unattended test client never does ({@link TestWindow}): with its attack key held it would
 * stop digging every tick. There the client counts as the focused game.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftTestWindowAttackMixin {
    @ModifyExpressionValue(method = "handleKeybinds", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/MouseHandler;isMouseGrabbed()Z"))
    private boolean legacyconnector$minesInTests(boolean grabbed) {
        return grabbed || TestWindow.hidden();
    }
}
