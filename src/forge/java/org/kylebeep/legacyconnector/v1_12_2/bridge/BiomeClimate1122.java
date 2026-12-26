package org.kylebeep.legacyconnector.v1_12_2.bridge;

import legacyconnector.v1_12_2.net.minecraft.world.biome.Biome;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.Mth;
import net.minecraft.world.level.FoliageColor;
import net.minecraft.world.level.GrassColor;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.level.LevelEvent;
import org.kylebeep.legacyconnector.core.worldgen.LegacyBiomeColors;
import net.minecraftforge.eventbus.api.EventPriority;

/**
 * A temperature 1.12.2 mods write into a legacy biome while the game runs (season mods), seen by the modern biome: it decides rain or snow and the
 * climate tint. What they changed before a world loads is a biome modifier ({@code LegacyClimateModifier}).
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

    /** The climate tint of a biome a mod made warmer or colder; the {@code BiomeEvent} listeners come after it ({@link LegacyBiomeColors}). */
    public static int grass(net.minecraft.world.level.biome.Biome biome, Biome legacy, double x, double z, int color) {
        float shift = shift(legacy);
        var effects = biome.getSpecialEffects();
        if (shift == 0 || effects.getGrassColorOverride().isPresent()) return color;
        var climate = biome.getModifiedClimateSettings();
        int tint = GrassColor.get(Mth.clamp(climate.temperature() + shift, 0, 1), Mth.clamp(climate.downfall(), 0, 1));
        // a roofed forest darkens what the listeners answered
        if (effects.getGrassColorModifier() == net.minecraft.world.level.biome.BiomeSpecialEffects.GrassColorModifier.DARK_FOREST) {
            tint = LegacyBiomeColors.color(LegacyBiomeColors.Kind.GRASS, biome, tint);
        }
        return effects.getGrassColorModifier().modifyColor(x, z, tint);
    }

    public static int foliage(net.minecraft.world.level.biome.Biome biome, Biome legacy, int color) {
        float shift = shift(legacy);
        if (shift == 0 || biome.getSpecialEffects().getFoliageColorOverride().isPresent()) return color;
        var climate = biome.getModifiedClimateSettings();
        return FoliageColor.get(Mth.clamp(climate.temperature() + shift, 0, 1), Mth.clamp(climate.downfall(), 0, 1));
    }

    /** A number that changes when the mods' temperatures or colours do. */
    public static int fingerprint(net.minecraft.core.Registry<net.minecraft.world.level.biome.Biome> biomes) {
        int hash = 1;
        for (Biome b : Registries1122.BIOMES.getValuesCollection()) hash = 31 * hash + Float.floatToIntBits(shift(b));
        boolean grass = LegacyBiomeColors.listened(LegacyBiomeColors.Kind.GRASS), foliage = LegacyBiomeColors.listened(LegacyBiomeColors.Kind.FOLIAGE);
        boolean water = LegacyBiomeColors.listened(LegacyBiomeColors.Kind.WATER);
        if (!grass && !foliage && !water) return hash;
        for (var b : biomes) {
            if (grass) hash = 31 * hash + LegacyBiomeColors.color(LegacyBiomeColors.Kind.GRASS, b, 0x91BD59);
            if (foliage) hash = 31 * hash + LegacyBiomeColors.color(LegacyBiomeColors.Kind.FOLIAGE, b, 0x77AB2F);
            if (water) hash = 31 * hash + LegacyBiomeColors.color(LegacyBiomeColors.Kind.WATER, b, 0x3F76E4);
        }
        return hash;
    }
}
