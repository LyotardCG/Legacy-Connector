package org.kylebeep.legacyconnector.mixin.compat;

import org.kylebeep.legacyconnector.compat.fusion.FusionModelParts;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * PACK COMPAT (mod id "fusion" 1.3 of 1.20.1, translated, with Sodium): Sodium overwrites this method, which the mod's own interpolation overrides; the
 * mod's is called instead ({@link FusionModelParts#upload}). Applied after Sodium's overwrite.
 */
@Mixin(targets = "net.minecraft.client.renderer.texture.SpriteContents$InterpolationData", priority = 1500)
public abstract class FusionInterpolationUploadMixin {
    @Inject(method = "uploadInterpolatedFrame", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$ownFrame(int x, int y, @Coerce Object ticker, CallbackInfo ci) {
        if (FusionModelParts.upload(this, x, y, ticker)) ci.cancel();
    }
}
