package org.kylepitcock.legacyconnector.v1_16_5.world;

import net.minecraft.world.level.levelgen.synth.PerlinNoise;
import net.minecraft.world.level.levelgen.synth.PerlinSimplexNoise;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/**
 * Forward stage A1: what 1.16's surface noises ({@link SurfaceNoise1165}) answered, and 1.16's end island height. Calls of
 * {@code getSurfaceNoiseValue} on the interface or on the game's noises come here ({@code forward/1.16.5/mc-calls.tsv}).
 */
public final class SurfaceNoises1165 {
    private SurfaceNoises1165() {
    }

    /** {@code noise.getSurfaceNoiseValue(x, y, yScale, yMax)} on any 1.16 surface noise. */
    public static double value(Object noise, double x, double y, double yScale, double yMax) {
        if (noise instanceof SurfaceNoise1165 own) return own.getSurfaceNoiseValue(x, y, yScale, yMax);
        if (noise instanceof PerlinSimplexNoise simplex) return simplex(simplex, x, y, yScale, yMax);
        if (noise instanceof PerlinNoise perlin) return perlin(perlin, x, y, yScale, yMax);
        throw new IllegalArgumentException("not a 1.16 surface noise: " + noise);
    }

    /** 1.16 {@code PerlinSimplexNoise.getSurfaceNoiseValue}: the two dimensional value, scaled by 0.55. */
    public static double simplex(PerlinSimplexNoise noise, double x, double y, double yScale, double yMax) {
        return noise.getValue(x, y, true) * 0.55D;
    }

    /** 1.16 {@code PerlinNoise.getSurfaceNoiseValue}: the value at height 0 with the given y scale and maximum. */
    @SuppressWarnings("deprecation")
    public static double perlin(PerlinNoise noise, double x, double y, double yScale, double yMax) {
        return noise.getValue(x, y, 0.0D, yScale, yMax, false);
    }

    private static final java.util.Map<net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator, SurfaceNoise1165> GENERATOR_NOISES =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /**
     * 1.16 {@code generator.surfaceNoise} (a subclass of the noise generator reads it; 1.18 dropped the field with the surface noise). 1.16 made it
     * in the constructor from the world seed, after the three noises before it: Perlin octaves -15 to 0 twice, -7 to 0, then octaves -3 to 0 as
     * simplex noise, or as Perlin noise for the settings that turned simplex surface noise off (a 1.16 mod's own settings say which; of the
     * game's, the nether and caves). Made the same way on first
     * read, with the running server's seed (0 without a server).
     */
    public static SurfaceNoise1165 generatorNoise(net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator generator) {
        synchronized (GENERATOR_NOISES) {
            return GENERATOR_NOISES.computeIfAbsent(generator, SurfaceNoises1165::makeGeneratorNoise);
        }
    }

    private static SurfaceNoise1165 makeGeneratorNoise(net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator generator) {
        var settings = generator.generatorSettings();
        NoiseSettings1165.Legacy own = NoiseSettings1165.own(settings.value().noiseSettings());
        boolean simplex = own != null ? own.useSimplexSurfaceNoise()
                : !settings.is(net.minecraft.world.level.levelgen.NoiseGeneratorSettings.NETHER)
                        && !settings.is(net.minecraft.world.level.levelgen.NoiseGeneratorSettings.CAVES);
        return seeded(worldSeed(), simplex);
    }

    /** The running server's world seed (0 without a server). */
    static long worldSeed() {
        net.minecraft.server.MinecraftServer server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        return server == null ? 0L : server.getWorldData().worldGenOptions().seed();
    }

    /** 1.16's surface noise of a noise generator seeded with {@code seed}, simplex or Perlin (see {@link #generatorNoise}). */
    static SurfaceNoise1165 seeded(long seed, boolean simplex) {
        net.minecraft.world.level.levelgen.WorldgenRandom random = new net.minecraft.world.level.levelgen.WorldgenRandom(
                new net.minecraft.world.level.levelgen.LegacyRandomSource(seed));
        PerlinNoise.createLegacyForBlendedNoise(random, java.util.stream.IntStream.rangeClosed(-15, 0));
        PerlinNoise.createLegacyForBlendedNoise(random, java.util.stream.IntStream.rangeClosed(-15, 0));
        PerlinNoise.createLegacyForBlendedNoise(random, java.util.stream.IntStream.rangeClosed(-7, 0));
        Object noise = simplex ? new PerlinSimplexNoise(random, java.util.List.of(-3, -2, -1, 0))
                : PerlinNoise.createLegacyForBlendedNoise(random, java.util.stream.IntStream.rangeClosed(-3, 0));
        return (x, y, yScale, yMax) -> value(noise, x, y, yScale, yMax);
    }

    private record Seeded(long seed, SurfaceNoise1165 noise) {}

    private static volatile Seeded simplexForRules;
    private static volatile Seeded perlinForRules;

    /**
     * The value 1.16's noise generator passed to a surface builder at block column x, z ({@code buildSurfaceAndBedrock}): its surface noise at a
     * sixteenth of the position, the local x as the Perlin variant's y maximum, times 15. For the layer's rule that runs 1.16 builders (world seed).
     */
    public static double builderValue(boolean simplex, int x, int z) {
        long seed = worldSeed();
        Seeded s = simplex ? simplexForRules : perlinForRules;
        if (s == null || s.seed() != seed) {
            s = new Seeded(seed, seeded(seed, simplex));
            if (simplex) simplexForRules = s;
            else perlinForRules = s;
        }
        return s.noise().getSurfaceNoiseValue(x * 0.0625D, z * 0.0625D, 0.0625D, (x & 15) * 0.0625D) * 15.0D;
    }

    private static volatile java.lang.invoke.MethodHandle endHeight;

    /**
     * 1.16 {@code TheEndBiomeSource.getHeightValue(islandNoise, x, z)}: the end's island height at that position (in steps of 8 blocks). 1.18
     * moved it, unchanged, into the end islands density function (private there): that method is asked.
     */
    public static float endHeight(SimplexNoise noise, int x, int z) {
        try {
            java.lang.invoke.MethodHandle h = endHeight;
            if (h == null) {
                java.lang.reflect.Method m = Class.forName("net.minecraft.world.level.levelgen.DensityFunctions$EndIslandDensityFunction")
                        .getDeclaredMethod("getHeightValue", SimplexNoise.class, int.class, int.class);
                m.setAccessible(true);
                endHeight = h = java.lang.invoke.MethodHandles.lookup().unreflect(m);
            }
            return (float) h.invokeExact(noise, x, z);
        } catch (Throwable e) {
            throw new IllegalStateException("the end island height of the game could not be reached", e);
        }
    }
}
