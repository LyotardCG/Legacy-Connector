package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.level.levelgen.WorldDimensions;
import org.kylebeep.legacyconnector.v1_18_2.world.StableDimensions1182;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Baked dimensions ask 1.18.2's {@code WorldGenSettings.stable()} before they count as experimental ({@link StableDimensions1182}). */
@Mixin(WorldDimensions.class)
public abstract class WorldDimensionsStableLegacy1182Mixin {
    @ModifyReturnValue(method = "bake", at = @At("RETURN"))
    private WorldDimensions.Complete legacyconnector$askStable(WorldDimensions.Complete baked) {
        return StableDimensions1182.baked(baked);
    }
}
