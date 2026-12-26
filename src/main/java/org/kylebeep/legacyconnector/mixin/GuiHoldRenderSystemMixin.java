package org.kylebeep.legacyconnector.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import org.kylebeep.legacyconnector.v1_7_10.client.GuiHold;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A shader chosen for a draw, or other matrices: the legacy rectangles held back ({@link GuiHold}) are drawn first. */
@Mixin(value = RenderSystem.class, remap = false)
public abstract class GuiHoldRenderSystemMixin {
    @Inject(method = {"setShader", "setProjectionMatrix", "applyModelViewMatrix"}, at = @At("HEAD"))
    private static void legacyconnector$settle(CallbackInfo ci) {
        GuiHold.settle();
    }
}
