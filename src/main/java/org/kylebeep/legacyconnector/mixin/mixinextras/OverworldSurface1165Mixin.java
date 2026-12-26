package org.kylebeep.legacyconnector.mixin.mixinextras;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.SurfaceRules;
import org.kylebeep.legacyconnector.v1_16_5.world.OverworldSurface1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** 1.16 biomes' own surface builders in the overworld without TerraBlender ({@link OverworldSurface1165}). */
@Mixin(NoiseGeneratorSettings.class)
public abstract class OverworldSurface1165Mixin {
    @ModifyReturnValue(method = "surfaceRule", at = @At("RETURN"))
    private SurfaceRules.RuleSource legacyconnector$legacySurfaces(SurfaceRules.RuleSource own) {
        return OverworldSurface1165.join((NoiseGeneratorSettings) (Object) this, own);
    }
}
