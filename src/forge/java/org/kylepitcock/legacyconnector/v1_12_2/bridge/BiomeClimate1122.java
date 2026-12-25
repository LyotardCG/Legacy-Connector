package org.kylepitcock.legacyconnector.v1_12_2.bridge;

import legacyconnector.v1_12_2.net.minecraft.world.biome.Biome;
import legacyconnector.v1_12_2.net.minecraftforge.common.MinecraftForge;
import legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.BiomeEvent;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.Mth;
import net.minecraft.world.level.FoliageColor;
import net.minecraft.world.level.GrassColor;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;

/**
 * What 1.12.2 mods change of a biome while the game runs, seen by the modern biome: a temperature written into the legacy biome (season mods; it
 * decides rain or snow and the climate tint) and the {@code BiomeEvent.GetGrassColor}, {@code GetFoliageColor} and {@code GetWaterColor} handlers.
 */
public final class BiomeClimate1122 {
    private BiomeClimate1122() {}

    /** On every modern biome ({@code BiomeClimate1122Mixin}): the 1.12.2 biome mods see there, set when a level loads. */
    public interface Linked {
        Biome legacyconnector$legacy();

        void legacyconnector$setLegacy(Biome biome);
    }

    public static void register() {
        // before the mods' own world load handlers, which may apply a season at once
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (LevelEvent.Load e) -> {
            if (!(e.getLevel() instanceof Level level)) return;
            for (var entry : level.registryAccess().registryOrThrow(Registries.BIOME).entrySet()) {
                ((Linked) (Object) entry.getValue()).legacyconnector$setLegacy(BiomeBridge1122.legacy(entry.getKey().location()));
            }
        });
    }

    public static float shift(Biome legacy) {
        return legacy == null ? 0 : legacy.mcc$temperatureShift();
    }

    public static int grass(net.minecraft.world.level.biome.Biome biome, Biome legacy, double x, double z, int color) {
        if (legacy == null) return color;
        float shift = shift(legacy);
        var effects = biome.getSpecialEffects();
        if (shift != 0 && effects.getGrassColorOverride().isEmpty()) {
            var climate = biome.getModifiedClimateSettings();
            color = effects.getGrassColorModifier().modifyColor(x, z,
                    GrassColor.get(Mth.clamp(climate.temperature() + shift, 0, 1), Mth.clamp(climate.downfall(), 0, 1)));
        }
        return wanted(BiomeEvent.GetGrassColor.class) ? Biome.mcc$color(new BiomeEvent.GetGrassColor(legacy, color)) : color;
    }

    public static int foliage(net.minecraft.world.level.biome.Biome biome, Biome legacy, int color) {
        if (legacy == null) return color;
        float shift = shift(legacy);
        if (shift != 0 && biome.getSpecialEffects().getFoliageColorOverride().isEmpty()) {
            var climate = biome.getModifiedClimateSettings();
            color = FoliageColor.get(Mth.clamp(climate.temperature() + shift, 0, 1), Mth.clamp(climate.downfall(), 0, 1));
        }
        return wanted(BiomeEvent.GetFoliageColor.class) ? Biome.mcc$color(new BiomeEvent.GetFoliageColor(legacy, color)) : color;
    }

    public static int water(Biome legacy, int color) {
        return legacy != null && wanted(BiomeEvent.GetWaterColor.class) ? Biome.mcc$color(new BiomeEvent.GetWaterColor(legacy, color)) : color;
    }

    private static boolean wanted(Class<? extends BiomeEvent> type) {
        return MinecraftForge.EVENT_BUS.mcc$hasListeners(type);
    }

    /** A number that changes when the mods' temperatures or colours do. */
    public static int fingerprint() {
        int hash = 1;
        for (Biome b : Registries1122.BIOMES.getValuesCollection()) {
            hash = 31 * hash + Float.floatToIntBits(shift(b));
            if (wanted(BiomeEvent.GetGrassColor.class)) hash = 31 * hash + Biome.mcc$color(new BiomeEvent.GetGrassColor(b, 0x91BD59));
            if (wanted(BiomeEvent.GetFoliageColor.class)) hash = 31 * hash + Biome.mcc$color(new BiomeEvent.GetFoliageColor(b, 0x77AB2F));
            if (wanted(BiomeEvent.GetWaterColor.class)) hash = 31 * hash + Biome.mcc$color(new BiomeEvent.GetWaterColor(b, 0x3F76E4));
        }
        return hash;
    }
}
