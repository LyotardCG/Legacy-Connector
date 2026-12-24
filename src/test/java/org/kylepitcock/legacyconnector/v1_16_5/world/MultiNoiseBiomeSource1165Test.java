package org.kylepitcock.legacyconnector.v1_16_5.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.datafixers.util.Pair;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * 1.16's own multi-noise biome source (loss row 112: a mod built one of its biome points through a constructor {@code @Invoker}): four noises of the seed
 * .. seed + 3, sampled at y 0, the closest point by 1.16's fitness wins; the level's climate sampler is not used.
 */
class MultiNoiseBiomeSource1165Test {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static Biome vanilla(net.minecraft.resources.ResourceKey<Biome> key) {
        return net.minecraft.data.registries.VanillaRegistries.createLookup().lookupOrThrow(Registries.BIOME).getOrThrow(key).value();
    }

    @Test
    void placesTheModsPointsWith116Sampling() {
        Biome cold = vanilla(Biomes.SNOWY_PLAINS);
        Biome warm = vanilla(Biomes.DESERT);
        ClimateParameters1165 coldPoint = new ClimateParameters1165(-0.5F, 0.0F, 0.0F, 0.0F, 0.0F);
        ClimateParameters1165 warmPoint = new ClimateParameters1165(0.5F, 0.0F, 0.0F, 0.0F, 0.0F);
        List<Pair<ClimateParameters1165, Supplier<Biome>>> points = List.of(Pair.of(coldPoint, () -> cold), Pair.of(warmPoint, () -> warm));
        // 1.16's default noise parameters of the nether source: first octave -7, amplitudes 1, 1
        NormalNoise.NoiseParameters p = new NormalNoise.NoiseParameters(-7, new DoubleArrayList(new double[] {1.0, 1.0}));
        long seed = 1234L;
        var source = MultiNoiseBiomeSource1165.create(seed, points, p, p, p, p);

        NormalNoise[] noises = new NormalNoise[4];
        for (int i = 0; i < 4; i++) noises[i] = NormalNoise.createLegacyNetherBiome(new WorldgenRandom(new LegacyRandomSource(seed + i)), p);
        Set<Biome> seen = new HashSet<>();
        for (int x = -64; x <= 64; x += 8) {
            for (int z = -64; z <= 64; z += 8) {
                ClimateParameters1165 sampled = new ClimateParameters1165((float) noises[0].getValue(x, 0, z), (float) noises[1].getValue(x, 0, z),
                        (float) noises[2].getValue(x, 0, z), (float) noises[3].getValue(x, 0, z), 0.0F);
                Biome expected = coldPoint.fitness(sampled) <= warmPoint.fitness(sampled) ? cold : warm;
                // y is not sampled, and the level's sampler is not read
                Biome got = source.getNoiseBiome(x, 37, z, Climate.empty()).value();
                assertSame(expected, got, "biome at " + x + ", " + z);
                seen.add(got);
            }
        }
        assertEquals(2, seen.size(), "both points are placed somewhere");
        assertTrue(source.possibleBiomes().stream().map(h -> h.value()).toList().containsAll(List.of(cold, warm)));
        assertEquals(seed, BiomeMembers1165.seed(source));
    }
}
