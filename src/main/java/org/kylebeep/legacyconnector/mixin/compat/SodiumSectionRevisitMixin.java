package org.kylebeep.legacyconnector.mixin.compat;

import org.kylebeep.legacyconnector.compat.SodiumSectionLists;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * PACK COMPAT (Sodium 0.8, mod id "sodium"): a section a 1.20.1 mod collected itself, whose update waits for its running build, is looked at again in the
 * next frame ({@link SodiumSectionLists#afterUpdate}). Does nothing without Sodium or without such a mod.
 */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager", remap = false)
public abstract class SodiumSectionRevisitMixin {
    @Inject(method = "update", at = @At("TAIL"), remap = false, require = 0)
    private void legacyconnector$sectionsOfAMod(CallbackInfo ci) {
        SodiumSectionLists.afterUpdate(this);
    }
}
