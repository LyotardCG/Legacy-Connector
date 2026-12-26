package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.kylebeep.legacyconnector.client.ItemUseFrame;
import org.kylebeep.legacyconnector.v1_7_10.client.LegacyRendererOverrides;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Legacy mods that replaced {@code Minecraft.entityRenderer} with a subclass (see {@link LegacyRendererOverrides}): the frame runs through its
 * {@code updateCameraAndRender}, which calls the modern frame as its {@code super}. A no-op without such a subclass.
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererLegacyFrameMixin1710 {
    @WrapMethod(method = "render", require = 0)
    private void legacyconnector$legacyFrame(DeltaTracker deltaTracker, boolean renderLevel, Operation<Void> original) {
        ItemUseFrame.drawing(true);
        try {
            if (!LegacyRendererOverrides.frame(deltaTracker.getGameTimeDeltaPartialTick(false), () -> original.call(deltaTracker, renderLevel))) {
                original.call(deltaTracker, renderLevel);
            }
        } finally {
            ItemUseFrame.drawing(false);
        }
    }

    @WrapMethod(method = "pick(F)V", require = 0)
    private void legacyconnector$legacyPick(float partialTick, Operation<Void> original) {
        if (!LegacyRendererOverrides.pick(partialTick)) original.call(partialTick);
    }
}
