package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.kylebeep.legacyconnector.v1_16_5.client.ProjectionArgs1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 1.16's {@code getProjectionMatrix} took what 1.21.1 hands {@code getFov} right before it ({@link ProjectionArgs1165}). */
@Mixin(GameRenderer.class)
public abstract class GameRendererFovCall1165Mixin {
    @Inject(method = "getFov", at = @At("HEAD"))
    private void legacyconnector$fovArguments(Camera camera, float partialTick, boolean useFovSetting, CallbackInfoReturnable<Double> cir) {
        ProjectionArgs1165.remember(camera, partialTick, useFovSetting);
    }
}
