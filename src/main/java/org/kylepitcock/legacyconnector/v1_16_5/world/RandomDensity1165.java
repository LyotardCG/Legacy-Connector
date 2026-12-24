package org.kylepitcock.legacyconnector.v1_16_5.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.stream.IntStream;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;
import net.minecraft.world.level.levelgen.synth.PerlinSimplexNoise;

/**
 * Density function {@code legacyconnector:random_density_1165}: 1.16's random density offset ({@code noise.random_density_offset} of a dimension's
 * noise settings), the per-column value 1.16 added to the {@code 1 - 2y/height} gradient before the density factor (the loader adds it times the
 * factor). As 1.16's {@code NoiseChunkGenerator.getRandomDensity}: the generator's fifth Perlin noise (octaves -15..0) of its seeded random, after the
 * limit, main and surface noises and 2620 skipped draws, sampled at 200 times the noise cell column. Seeded with the world seed, like the layer's
 * other 1.16 terrain noises (1.16 used the dimension file's seed).
 */
public final class RandomDensity1165 implements DensityFunction.SimpleFunction {
    public static final MapCodec<RandomDensity1165> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.intRange(1, 64).fieldOf("cell_width").forGetter(f -> f.cellWidth)).apply(i, RandomDensity1165::new));
    private static final KeyDispatchDataCodec<RandomDensity1165> DATA_CODEC = KeyDispatchDataCodec.of(CODEC);
    /** 1.16's bounds: {@code -2 * 0.009486607142857142} and {@code 0.006640625}. */
    private static final double MIN = -2.0 * 0.009486607142857142;
    private static final double MAX = 0.006640625;

    private final int cellWidth;
    private volatile Seeded seeded;

    private record Seeded(long seed, PerlinNoise depth) {}

    public RandomDensity1165(int cellWidth) {
        this.cellWidth = cellWidth;
    }

    /**
     * 1.16's depth noise of a generator seeded with {@code seed}: the draws of the noises made before it, in 1.16's order. The surface noise (simplex
     * or Perlin, octaves -3..0) takes 262 draws per octave either way.
     */
    static PerlinNoise depthNoise(long seed) {
        WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(seed));
        Noises1165.perlin(random, IntStream.rangeClosed(-15, 0));   // min limit
        Noises1165.perlin(random, IntStream.rangeClosed(-15, 0));   // max limit
        Noises1165.perlin(random, IntStream.rangeClosed(-7, 0));    // main
        new PerlinSimplexNoise(random, IntStream.rangeClosed(-3, 0).boxed().toList());   // surface
        random.consumeCount(2620);
        return Noises1165.perlin(random, IntStream.rangeClosed(-15, 0));
    }

    /** 1.16's {@code getRandomDensity(cellX, cellZ)}. */
    static double value(PerlinNoise depth, int cellX, int cellZ) {
        double d0 = depth.getValue(cellX * 200, 10.0, cellZ * 200, 1.0, 0.0, true);
        double d1 = d0 < 0.0 ? -d0 * 0.3 : d0;
        double d2 = d1 * 24.575625 - 2.0;
        return d2 < 0.0 ? d2 * 0.009486607142857142 : Math.min(d2, 1.0) * 0.006640625;
    }

    private PerlinNoise noise() {
        long seed = worldSeed();
        Seeded s = seeded;
        if (s == null || s.seed() != seed) {
            s = new Seeded(seed, depthNoise(seed));
            seeded = s;
        }
        return s.depth();
    }

    private static long worldSeed() {
        var server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        return server != null ? server.getWorldData().worldGenOptions().seed() : 0L;
    }

    @Override
    public double compute(FunctionContext context) {
        return value(noise(), Mth.floorDiv(context.blockX(), cellWidth), Mth.floorDiv(context.blockZ(), cellWidth));
    }

    @Override
    public double minValue() {
        return MIN;
    }

    @Override
    public double maxValue() {
        return MAX;
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return DATA_CODEC;
    }
}
