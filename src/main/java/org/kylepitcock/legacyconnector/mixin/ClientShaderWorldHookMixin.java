package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSitesShader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Coremod hook site of 1.7.10's {@code EntityRenderer.updateCameraAndRender} world draw (generic, {@link CoremodSitesShader#RENDER_WORLD}): runs
 * the hooks right after the modern world draw, before the GUI. No-op without such hooks.
 */
@CoremodHook
@Mixin(GameRenderer.class)
public abstract class ClientShaderWorldHookMixin {
    @WrapOperation(method = "render(Lnet/minecraft/client/DeltaTracker;Z)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;renderLevel(Lnet/minecraft/client/DeltaTracker;)V"), require = 0)
    private void legacyconnector$coremodWorldDrawn(GameRenderer renderer, DeltaTracker delta, Operation<Void> original) {
        original.call(renderer, delta);
        if (CoremodSitesShader.RENDER_WORLD.listed()) CoremodSitesShader.worldDrawn(delta.getGameTimeDeltaPartialTick(false));
    }
}
