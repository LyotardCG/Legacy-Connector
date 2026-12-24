package org.kylepitcock.legacyconnector.v1_16_5.world;

import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.doubles.DoubleList;
import it.unimi.dsi.fastutil.ints.IntRBTreeSet;
import it.unimi.dsi.fastutil.ints.IntSortedSet;
import java.lang.invoke.VarHandle;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;

/**
 * Forward stage A1: 1.16's noise constructors and seeding that 1.18 changed. 1.16 built its noises from one random, octave by octave
 * ({@code new PerlinNoise(random, octaves)}); 1.18 kept that way of building them for the noises that must stay as 1.16 made them (the blended
 * terrain noise, the legacy nether biome noise), so a 1.16 mod's noise is made by those and gives the values it gave in 1.16. 1.18 dropped positive
 * octaves from that way ("Positive octaves are temporarily disabled"); a noise with positive octaves is built as 1.16 built it, octave noise by
 * octave noise ({@link #withPositiveOctaves}), in a 1.21.1 noise of the same octaves and amplitudes, whose sums are 1.16's.
 */
public final class Noises1165 {

    private Noises1165() {
    }

    /** 1.16's {@code new PerlinNoise(random, IntStream octaves)}. */
    public static PerlinNoise perlin(WorldgenRandom random, IntStream octaves) {
        return perlin(random, octaves.boxed().collect(Collectors.toList()));
    }

    /** 1.16's {@code new PerlinNoise(random, List<Integer> octaves)}. */
    public static PerlinNoise perlin(WorldgenRandom random, List<Integer> octaves) {
        if (octaves.isEmpty()) throw new IllegalArgumentException("Need some octaves!");
        IntSortedSet sorted = new IntRBTreeSet(octaves);
        if (sorted.lastInt() > 0) return withPositiveOctaves(random, sorted);
        return PerlinNoise.createLegacyForBlendedNoise(random, octaves.stream().mapToInt(Integer::intValue));
    }

    /**
     * 1.16's {@code PerlinNoise(random, octaves)} for octaves above 0 (1.16.5 bytecode): one octave noise array, index {@code octave - first}, with
     * amplitude 1 at each octave asked for. The noise of octave 0 is made first from the random (always, even when octave 0 is not asked for); the
     * octaves below 0 follow from the same random, highest first (an octave not asked for skips the 262 values a noise reads); the octaves above 0
     * come from a second random seeded with that first noise's value at the origin times {@code Long.MAX_VALUE}, lowest first. 1.21.1's
     * {@code PerlinNoise} sums its octave noises exactly as 1.16's did (input and value factors from the first octave and the count), so the
     * noises are set into a 1.21.1 noise of the same first octave and amplitudes (made from a throwaway random; the mod's random is read only as
     * 1.16 read it).
     */
    static PerlinNoise withPositiveOctaves(RandomSource random, IntSortedSet octaves) {
        int first = octaves.firstInt();
        int size = octaves.lastInt() - first + 1;
        int zero = -first;
        DoubleList amplitudes = new DoubleArrayList(new double[size]);
        for (int octave : octaves) amplitudes.set(octave - first, 1.0);
        ImprovedNoise[] levels = new ImprovedNoise[size];
        ImprovedNoise origin = new ImprovedNoise(random);
        if (zero >= 0 && zero < size && amplitudes.getDouble(zero) != 0.0) levels[zero] = origin;
        for (int k = zero - 1; k >= 0; k--) {
            if (k < size && amplitudes.getDouble(k) != 0.0) levels[k] = new ImprovedNoise(random);
            else random.consumeCount(262);
        }
        if (zero < size - 1) {
            @SuppressWarnings("deprecation")
            long seed = (long) (origin.noise(0.0, 0.0, 0.0, 0.0, 0.0) * 9.223372036854776E18);
            RandomSource upper = new WorldgenRandom(new LegacyRandomSource(seed));
            for (int m = zero + 1; m < size; m++) {
                if (m >= 0 && amplitudes.getDouble(m) != 0.0) levels[m] = new ImprovedNoise(upper);
                else upper.consumeCount(262);
            }
        }
        PerlinNoise noise = PerlinNoise.create(new LegacyRandomSource(0L), first, amplitudes);
        System.arraycopy(levels, 0, noise.noiseLevels, 0, size);
        // the noise reaches other threads through the mod's own publication; the octave writes come before it
        VarHandle.releaseFence();
        return noise;
    }

    /** 1.16's {@code NormalNoise.create(random, firstOctave, amplitudes)}: two 1.16 Perlin noises of the same random. */
    public static NormalNoise normal(WorldgenRandom random, int firstOctave, DoubleList amplitudes) {
        return NormalNoise.createLegacyNetherBiome(random, new NormalNoise.NoiseParameters(firstOctave, amplitudes));
    }

    /**
     * 1.16's {@code random.setLargeFeatureWithSalt(seed, x, z, salt)}: seeds the random as 1.21.1 does and returns the seed (1.18 made it void), the
     * same {@code x * 341873128712 + z * 132897987541 + seed + salt}.
     */
    public static long setLargeFeatureWithSalt(WorldgenRandom random, long seed, int x, int z, int salt) {
        random.setLargeFeatureWithSalt(seed, x, z, salt);
        return (long) x * 341873128712L + (long) z * 132897987541L + seed + (long) salt;
    }
}
