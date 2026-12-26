package org.kylebeep.legacyconnector.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.debug.DebugRenderer;
import org.kylebeep.legacyconnector.mixinplugin.ReportUnapplied;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the debug overlays a 1.12.2 or older mod switched on in {@code Minecraft.debugRenderer} (the modern game only calls the chunk borders). */
@ReportUnapplied
@Mixin(DebugRenderer.class)
public abstract class DebugRenderer1122Mixin {
    @Inject(method = "render", at = @At("TAIL"), require = 0)
    private void legacyconnector$legacyOverlays(PoseStack pose, MultiBufferSource.BufferSource buffers, double x, double y, double z, CallbackInfo ci) {
        var legacy = legacyconnector.v1_12_2.net.minecraft.client.Minecraft.getMinecraft();
        if (legacy != null && legacy.debugRenderer != null) legacy.debugRenderer.mcc$renderFrame(pose, buffers, x, y, z);
    }
}
