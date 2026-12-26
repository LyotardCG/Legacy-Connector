package org.kylebeep.legacyconnector.mixin.compat;

import org.kylebeep.legacyconnector.compat.fusion.FusionQuadTint;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * PACK COMPAT (Sodium 0.8, mod id "sodium", with a translated Fusion): where Sodium colours a quad, in chunks and outside them, a texture with a biome
 * tint of its own gets it ({@link FusionQuadTint}). Costs one comparison for every other quad; does nothing without Sodium.
 */
@Pseudo
@Mixin(targets = {"net.caffeinemc.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderer",
        "net.caffeinemc.mods.sodium.client.render.frapi.render.NonTerrainBlockRenderContext"}, remap = false)
public abstract class SodiumQuadTintMixin {
    @Inject(method = "colorizeQuad(Lnet/caffeinemc/mods/sodium/client/render/frapi/mesh/MutableQuadViewImpl;I)V", at = @At("HEAD"), cancellable = true,
            remap = false, require = 0)
    private void legacyconnector$textureTint(@Coerce Object quad, int colorIndex, CallbackInfo ci) {
        if (colorIndex == FusionQuadTint.TINT_INDEX && FusionQuadTint.tint(this, quad)) ci.cancel();
    }
}
