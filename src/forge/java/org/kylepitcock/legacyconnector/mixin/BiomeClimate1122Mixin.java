package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.level.biome.Biome;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.BiomeClimate1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A modern biome follows the 1.12.2 biome mods see there ({@link BiomeClimate1122}). The final colours are changed, not the climate tint they come
 * from: Embeddium replaces both colour methods.
 */
@Mixin(Biome.class)
public abstract class BiomeClimate1122Mixin implements BiomeClimate1122.Linked {
    @Unique
    private legacyconnector.v1_12_2.net.minecraft.world.biome.Biome legacyconnector$legacy;

    @Override
    public legacyconnector.v1_12_2.net.minecraft.world.biome.Biome legacyconnector$legacy() {
        return legacyconnector$legacy;
    }

    @Override
    public void legacyconnector$setLegacy(legacyconnector.v1_12_2.net.minecraft.world.biome.Biome biome) {
        legacyconnector$legacy = biome;
    }

    /** After the biome's own cache of temperatures, which would keep an old season. */
    @ModifyReturnValue(method = "getTemperature", at = @At("RETURN"))
    private float legacyconnector$season(float temperature) {
        return temperature + BiomeClimate1122.shift(legacyconnector$legacy);
    }

    @ModifyReturnValue(method = "getGrassColor", at = @At("RETURN"))
    private int legacyconnector$grass(int color, double x, double z) {
        return BiomeClimate1122.grass((Biome) (Object) this, legacyconnector$legacy, x, z, color);
    }

    @ModifyReturnValue(method = "getFoliageColor", at = @At("RETURN"))
    private int legacyconnector$foliage(int color) {
        return BiomeClimate1122.foliage((Biome) (Object) this, legacyconnector$legacy, color);
    }

    @ModifyReturnValue(method = "getWaterColor", at = @At("RETURN"))
    private int legacyconnector$water(int color) {
        return BiomeClimate1122.water(legacyconnector$legacy, color);
    }
}
