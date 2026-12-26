package legacyconnector.v1_7_10.net.minecraft.world.gen;

import java.util.Random;

/** Octaves of simplex noise (vanilla's "Perlin" generator, used by biome terrain and swamp colouring). */
public class NoiseGeneratorPerlin extends NoiseGenerator {
    private final NoiseGeneratorSimplex[] octaves;
    private final int levels;

    public NoiseGeneratorPerlin(Random random, int levels) {
        this.levels = levels;
        this.octaves = new NoiseGeneratorSimplex[levels];
        for (int i = 0; i < levels; i++) octaves[i] = new NoiseGeneratorSimplex(random);
    }

    /** func_151601_a: noise at (x, z). */
    public double func_151601_a(double x, double z) {
        double sum = 0.0D, scale = 1.0D;
        for (int i = 0; i < levels; i++) {
            sum += octaves[i].func_151605_a(x * scale, z * scale) / scale;
            scale /= 2.0D;
        }
        return sum;
    }

    /** func_151599_a: {@link #func_151600_a} with the game's own persistence, 0.5. */
    public double[] func_151599_a(double[] out, double x, double z, int sizeX, int sizeZ, double scaleX, double scaleZ, double frequency) {
        return func_151600_a(out, x, z, sizeX, sizeZ, scaleX, scaleZ, frequency, 0.5D);
    }

    /**
     * func_151600_a: {@code sizeX * sizeZ} values, z outermost. An octave's step is scaled by the frequency and the persistence, its strength divided by
     * the persistence: with the game's 0.5 each octave is twice as strong and half as fine as the one before it.
     */
    public double[] func_151600_a(double[] out, double x, double z, int sizeX, int sizeZ, double scaleX, double scaleZ, double frequency,
            double persistence) {
        if (out == null || out.length < sizeX * sizeZ) out = new double[sizeX * sizeZ];
        else java.util.Arrays.fill(out, 0.0D);
        double fade = 1.0D, step = 1.0D;
        for (int i = 0; i < levels; i++) {
            octaves[i].func_151606_a(out, x, z, sizeX, sizeZ, scaleX * step * fade, scaleZ * step * fade, 0.55D / fade);
            step *= frequency;
            fade *= persistence;
        }
        return out;
    }
}
