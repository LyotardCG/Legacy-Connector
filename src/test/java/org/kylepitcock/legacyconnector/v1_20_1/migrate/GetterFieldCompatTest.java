package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.reflect.Field;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.biome.BiomeSpecialEffects;
import net.minecraft.world.level.biome.MobSpawnSettings;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A 1.20.1 mod's write of a field NeoForge turns into a getter sets the field itself, as it did on Forge 1.20.1. */
class GetterFieldCompatTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void aWrittenClimateIsTheFieldsValue() throws Exception {
        Biome biome = new Biome.BiomeBuilder().hasPrecipitation(true).temperature(0.8F).downfall(0.4F)
                .specialEffects(new BiomeSpecialEffects.Builder().fogColor(0).waterColor(0).waterFogColor(0).skyColor(0).build())
                .mobSpawnSettings(MobSpawnSettings.EMPTY).generationSettings(BiomeGenerationSettings.EMPTY).build();
        Biome.ClimateSettings frozen = new Biome.ClimateSettings(true, -0.5F, Biome.TemperatureModifier.NONE, 0.4F);
        GetterFieldCompat.setClimateSettings(biome, frozen);
        Field f = Biome.class.getDeclaredField("climateSettings");
        f.setAccessible(true);
        assertSame(frozen, f.get(biome));
        // the game reads the value with biome modifiers applied, built when the biome was made: unchanged, as on Forge 1.20.1
        assertEquals(0.8F, GetterFieldCompat.climateSettings(biome).temperature());
    }
}
