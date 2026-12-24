package org.kylepitcock.legacyconnector.mixin.compat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;
import org.kylepitcock.legacyconnector.v1_12_2.compat.srparasites.SrpBlizzard1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Mod-specific (srparasites): its blizzard replaces vanilla rain and snow and hides the sunrise colours; see {@link SrpBlizzard1122}. */
@Mixin(LevelRenderer.class)
public abstract class SrpBlizzardSkyMixin {
    @WrapOperation(method = "renderSnowAndRain", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/biome/Biome;getPrecipitationAt(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/biome/Biome$Precipitation;"))
    private Biome.Precipitation legacyconnector$noVanillaPrecipitation(Biome biome, BlockPos pos, Operation<Biome.Precipitation> original) {
        return SrpBlizzard1122.intensity(Minecraft.getInstance().getFrameTime()) > 0 ? Biome.Precipitation.NONE : original.call(biome, pos);
    }

    @WrapOperation(method = "renderSky", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/DimensionSpecialEffects;getSunriseColor(FF)[F"))
    private float[] legacyconnector$noSunrise(DimensionSpecialEffects effects, float timeOfDay, float partialTick, Operation<float[]> original) {
        return SrpBlizzard1122.intensity(partialTick) > 0 ? null : original.call(effects, timeOfDay, partialTick);
    }
}
