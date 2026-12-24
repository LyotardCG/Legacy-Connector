package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import org.kylepitcock.legacyconnector.v1_16_5.client.AlphaTest1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A block entity's renderer (in the level and as an item) draws with 1.16's alpha test off ({@link AlphaTest1165}). */
@Mixin(BlockEntityRenderDispatcher.class)
public abstract class BlockEntityRenderAlphaTest1165Mixin {
    @Inject(method = "tryRender", at = @At("HEAD"), require = 0)
    private static void legacyconnector$alphaTestEnter(CallbackInfo ci) {
        AlphaTest1165.enterRenderer();
    }

    @Inject(method = "tryRender", at = @At("RETURN"), require = 0)
    private static void legacyconnector$alphaTestLeave(CallbackInfo ci) {
        AlphaTest1165.leaveRenderer();
    }
}
