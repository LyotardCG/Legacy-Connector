package org.kylebeep.legacyconnector.mixin.compat;

import org.kylebeep.legacyconnector.compat.unidict.UniDictIeIntegrationCompat;
import org.kylebeep.legacyconnector.core.LegacyMods;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * UniDict's villager integration reflects on 1.12 Immersive Engineering's trade classes in its own constructor; a modern IE has none of them.
 * (The call is in {@code VillagerIntegration}, not in {@code IntegrationModule}: hooked there it never ran.)
 */
@Pseudo
@Mixin(targets = "wanion.unidict.integration.VillagerIntegration", remap = false)
public abstract class UniDictVillagerTradeGuardMixin {
    @Redirect(
            method = "prepareReflectionFromMods()V",
            at = @At(
                    value = "INVOKE",
                    target = "Llegacyconnector/v1_12_2/net/minecraftforge/fml/common/Loader;isModLoaded(Ljava/lang/String;)Z"),
            require = 0,
            remap = false)
    private boolean legacyconnector$skipUnavailableNativeIeTradeClasses(String modId) {
        if (UniDictIeIntegrationCompat.shouldTreatLegacyIeAsUnavailable(
                modId, LegacyMods.sharedWithModernMod("immersiveengineering"))) {
            return false;
        }
        return legacyconnector.v1_12_2.net.minecraftforge.fml.common.Loader.isModLoaded(modId);
    }
}
