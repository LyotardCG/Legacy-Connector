package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import org.kylepitcock.legacyconnector.v1_16_5.client.AlphaTest1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** An entity's renderer draws with 1.16's alpha test off ({@link AlphaTest1165}). */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderAlphaTest1165Mixin {
    @Inject(method = "render", at = @At("HEAD"), require = 0)
    private void legacyconnector$alphaTestEnter(CallbackInfo ci) {
        AlphaTest1165.enterRenderer();
    }

    @Inject(method = "render", at = @At("RETURN"), require = 0)
    private void legacyconnector$alphaTestLeave(CallbackInfo ci) {
        AlphaTest1165.leaveRenderer();
    }
}
