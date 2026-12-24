package org.kylepitcock.legacyconnector.v1_16_5.world;

import java.util.stream.IntStream;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/**
 * 1.16's noise terrain ({@code NoiseChunkGenerator}'s noises and its density column), seeded as 1.16 seeded them. Pure: the noises are made once and
 * only read after, so one instance serves every generation thread. The biome part of the column (1.16 blended the depth and scale of the 5x5 noise
 * cells around a column) is asked from a {@link Terrain}. Checked against 1.16.5's own noise classes and layer stack ({@code NoiseTerrain1165Test}).
 */
public final class NoiseTerrain1165 {
    /** 1.16's {@code BIOME_WEIGHTS}: the weight of each of the 5x5 cells around a column, {@code 10 / sqrt(dx^2 + dz^2 + 0.2)}. */
    public static final float[] BIOME_WEIGHTS = new float[25];

    static {
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) BIOME_WEIGHTS[x + 2 + (z + 2) * 5] = 10.0F / Mth.sqrt(x * x + z * z + 0.2F);
        }
    }

    /** No vanilla 1.16 biome has this number. */
    public static final long NONE = Long.MIN_VALUE;
    private static final long[] VANILLA = new long[256];

    static {
        java.util.Arrays.fill(VANILLA, NONE);
        // 1.16.5's BiomeRegistry / BiomeMaker: number, depth, scale. 1.18 folded several of these into one biome (mountain_edge and mountains are
        // windswept_hills now), so the terrain reads them by the 1.16 number the layer gives, not by the 1.21 biome.
        float[][] table = {{0, -1.0F, 0.1F}, {1, 0.125F, 0.05F}, {2, 0.125F, 0.05F}, {3, 1.0F, 0.5F}, {4, 0.1F, 0.2F}, {5, 0.2F, 0.2F},
                {6, -0.2F, 0.1F}, {7, -0.5F, 0.0F}, {8, 0.1F, 0.2F}, {9, 0.1F, 0.2F}, {10, -1.0F, 0.1F}, {11, -0.5F, 0.0F}, {12, 0.125F, 0.05F},
                {13, 0.45F, 0.3F}, {14, 0.2F, 0.3F}, {15, 0.0F, 0.025F}, {16, 0.0F, 0.025F}, {17, 0.45F, 0.3F}, {18, 0.45F, 0.3F},
                {19, 0.45F, 0.3F}, {20, 0.8F, 0.3F}, {21, 0.1F, 0.2F}, {22, 0.45F, 0.3F}, {23, 0.1F, 0.2F}, {24, -1.8F, 0.1F}, {25, 0.1F, 0.8F},
                {26, 0.0F, 0.025F}, {27, 0.1F, 0.2F}, {28, 0.45F, 0.3F}, {29, 0.1F, 0.2F}, {30, 0.2F, 0.2F}, {31, 0.45F, 0.3F}, {32, 0.2F, 0.2F},
                {33, 0.45F, 0.3F}, {34, 1.0F, 0.5F}, {35, 0.125F, 0.05F}, {36, 1.5F, 0.025F}, {37, 0.1F, 0.2F}, {38, 1.5F, 0.025F},
                {39, 1.5F, 0.025F}, {40, 0.1F, 0.2F}, {41, 0.1F, 0.2F}, {42, 0.1F, 0.2F}, {43, 0.1F, 0.2F}, {44, -1.0F, 0.1F}, {45, -1.0F, 0.1F},
                {46, -1.0F, 0.1F}, {47, -1.8F, 0.1F}, {48, -1.8F, 0.1F}, {49, -1.8F, 0.1F}, {50, -1.8F, 0.1F}, {127, 0.1F, 0.2F},
                {129, 0.125F, 0.05F}, {130, 0.225F, 0.25F}, {131, 1.0F, 0.5F}, {132, 0.1F, 0.4F}, {133, 0.3F, 0.4F}, {134, -0.1F, 0.3F},
                {140, 0.425F, 0.45000002F}, {149, 0.2F, 0.4F}, {151, 0.2F, 0.4F}, {155, 0.2F, 0.4F}, {156, 0.55F, 0.5F}, {157, 0.2F, 0.4F},
                {158, 0.3F, 0.4F}, {160, 0.2F, 0.2F}, {161, 0.2F, 0.2F}, {162, 1.0F, 0.5F}, {163, 0.3625F, 1.225F}, {164, 1.05F, 1.2125001F},
                {165, 0.1F, 0.2F}, {166, 0.45F, 0.3F}, {167, 0.45F, 0.3F}, {168, 0.1F, 0.2F}, {169, 0.45F, 0.3F}, {170, 0.1F, 0.2F},
                {171, 0.1F, 0.2F}, {172, 0.1F, 0.2F}, {173, 0.1F, 0.2F}};
        for (float[] e : table) VANILLA[(int) e[0]] = pack(e[1], e[2]);
    }

    /** The depth and scale 1.16.5 gave its vanilla biome {@code number}, or {@link #NONE}. */
    public static long vanilla(int number) {
        return number >= 0 && number < VANILLA.length ? VANILLA[number] : NONE;
    }

    /** The 1.16 depth and scale of the biome at noise cell {@code x, z} (packed: {@link #pack}). */
    @FunctionalInterface
    public interface Terrain {
        long at(int cellX, int cellZ);
    }

    /** A depth and scale as one value (two floats), so a per-chunk grid of them is one array. */
    public static long pack(float depth, float scale) {
        return (long) Float.floatToRawIntBits(depth) << 32 | Float.floatToRawIntBits(scale) & 0xFFFFFFFFL;
    }

    public static float depth(long packed) {
        return Float.intBitsToFloat((int) (packed >>> 32));
    }

    public static float scale(long packed) {
        return Float.intBitsToFloat((int) packed);
    }

    final NoiseSettings1165.Legacy legacy;
    /** 1.16's noise height (256 for the overworld), cell width and height in blocks, and cell count in height. */
    final int height;
    final int cellWidth;
    final int cellHeight;
    final int cellCountY;
    final int seaLevel;
    final long seed;
    final PerlinNoise minLimit;
    final PerlinNoise maxLimit;
    final PerlinNoise main;
    final PerlinNoise depthNoise;
    final SurfaceNoise1165 surface;
    /** 1.16's island noise (end-like settings), else null. */
    final SimplexNoise island;

    /**
     * 1.16's {@code NoiseChunkGenerator(source, seed, settings)}: four Perlin noises (octaves -15..0, -15..0, -7..0, then the surface noise, simplex
     * or Perlin -3..0), 2620 draws skipped, the depth noise (-15..0); the island noise from its own random (17292 draws skipped).
     */
    public NoiseTerrain1165(NoiseSettings1165.Legacy legacy, int height, int sizeHorizontal, int sizeVertical, int seaLevel, long seed) {
        this.legacy = legacy;
        this.height = height;
        this.cellWidth = sizeHorizontal * 4;
        this.cellHeight = sizeVertical * 4;
        this.cellCountY = height / cellHeight;
        this.seaLevel = seaLevel;
        this.seed = seed;
        WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(seed));
        this.minLimit = Noises1165.perlin(random, IntStream.rangeClosed(-15, 0));
        this.maxLimit = Noises1165.perlin(random, IntStream.rangeClosed(-15, 0));
        this.main = Noises1165.perlin(random, IntStream.rangeClosed(-7, 0));
        Object surfaceNoise = legacy.useSimplexSurfaceNoise()
                ? new net.minecraft.world.level.levelgen.synth.PerlinSimplexNoise(random, java.util.List.of(-3, -2, -1, 0))
                : Noises1165.perlin(random, IntStream.rangeClosed(-3, 0));
        this.surface = (x, y, yScale, yMax) -> SurfaceNoises1165.value(surfaceNoise, x, y, yScale, yMax);
        random.consumeCount(2620);
        this.depthNoise = Noises1165.perlin(random, IntStream.rangeClosed(-15, 0));
        if (legacy.islandNoiseOverride()) {
            WorldgenRandom islands = new WorldgenRandom(new LegacyRandomSource(seed));
            islands.consumeCount(17292);
            this.island = new SimplexNoise(islands);
        } else {
            this.island = null;
        }
    }

    /** 1.16's {@code sampleAndClampNoise(x, y, z, xzScale, yScale, xzFactor, yFactor)}: the limit noises blended by the main noise. */
    @SuppressWarnings("deprecation")
    public double sampleAndClampNoise(int x, int y, int z, double xzScale, double yScale, double xzFactor, double yFactor) {
        double min = 0.0;
        double max = 0.0;
        double mainValue = 0.0;
        double frequency = 1.0;
        for (int i = 0; i < 16; i++) {
            double dx = PerlinNoise.wrap(x * xzScale * frequency);
            double dy = PerlinNoise.wrap(y * yScale * frequency);
            double dz = PerlinNoise.wrap(z * xzScale * frequency);
            double ys = yScale * frequency;
            ImprovedNoise n = minLimit.getOctaveNoise(i);
            if (n != null) min += n.noise(dx, dy, dz, ys, y * ys) / frequency;
            n = maxLimit.getOctaveNoise(i);
            if (n != null) max += n.noise(dx, dy, dz, ys, y * ys) / frequency;
            if (i < 8) {
                n = main.getOctaveNoise(i);
                if (n != null) {
                    mainValue += n.noise(PerlinNoise.wrap(x * xzFactor * frequency), PerlinNoise.wrap(y * yFactor * frequency),
                            PerlinNoise.wrap(z * xzFactor * frequency), yFactor * frequency, y * yFactor * frequency) / frequency;
                }
            }
            frequency /= 2.0;
        }
        return Mth.clampedLerp(min / 512.0, max / 512.0, (mainValue / 10.0 + 1.0) / 2.0);
    }

    /** 1.16's {@code getRandomDensity(cellX, cellZ)}. */
    public double getRandomDensity(int cellX, int cellZ) {
        return RandomDensity1165.value(depthNoise, cellX, cellZ);
    }

    /** 1.16's {@code fillNoiseColumn(column, cellX, cellZ)}: the density at each cell corner of the column (cell count + 1 values). */
    public void fillNoiseColumn(double[] column, int cellX, int cellZ, Terrain terrain) {
        double offset;
        double factor;
        if (island != null) {
            offset = SurfaceNoises1165.endHeight(island, cellX, cellZ) - 8.0F;
            factor = offset > 0.0 ? 0.25 : 1.0;
        } else {
            float scales = 0.0F;
            float depths = 0.0F;
            float weights = 0.0F;
            float centre = depth(terrain.at(cellX, cellZ));
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    long t = terrain.at(cellX + dx, cellZ + dz);
                    float depth = depth(t);
                    float scale = scale(t);
                    if (legacy.amplified() && depth > 0.0F) {
                        depth = 1.0F + depth * 2.0F;
                        scale = 1.0F + scale * 4.0F;
                    }
                    float weight = (depth(t) > centre ? 0.5F : 1.0F) * BIOME_WEIGHTS[dx + 2 + (dz + 2) * 5] / (depth + 2.0F);
                    scales += scale * weight;
                    depths += depth * weight;
                    weights += weight;
                }
            }
            float depth = depths / weights;
            float scale = scales / weights;
            double d = depth * 0.5F - 0.125F;
            double s = scale * 0.9F + 0.1F;
            offset = d * 0.265625;
            factor = 96.0 / s;
        }
        NoiseSamplingSettings1165 sampling = legacy.sampling();
        double xzScale = 684.412 * sampling.xzScale();
        double yScale = 684.412 * sampling.yScale();
        double xzFactor = xzScale / sampling.xzFactor();
        double yFactor = yScale / sampling.yFactor();
        double topTarget = legacy.topSlide().target();
        double topSize = legacy.topSlide().size();
        double topOffset = legacy.topSlide().offset();
        double bottomTarget = legacy.bottomSlide().target();
        double bottomSize = legacy.bottomSlide().size();
        double bottomOffset = legacy.bottomSlide().offset();
        double randomDensity = legacy.randomDensityOffset() ? getRandomDensity(cellX, cellZ) : 0.0;
        double densityFactor = legacy.densityFactor();
        double densityOffset = legacy.densityOffset();
        for (int y = 0; y <= cellCountY; y++) {
            double noise = sampleAndClampNoise(cellX, y, cellZ, xzScale, yScale, xzFactor, yFactor);
            double gradient = 1.0 - y * 2.0 / cellCountY + randomDensity;
            double density = gradient * densityFactor + densityOffset;
            double falloff = (density + offset) * factor;
            noise += falloff > 0.0 ? falloff * 4.0 : falloff;
            if (topSize > 0.0) noise = Mth.clampedLerp(topTarget, noise, (cellCountY - y - topOffset) / topSize);
            if (bottomSize > 0.0) noise = Mth.clampedLerp(bottomTarget, noise, (y - bottomOffset) / bottomSize);
            column[y] = noise;
        }
    }

    /** A column source: 1.16's own fill, or a mod generator's {@code fillNoiseColumn} override. */
    @FunctionalInterface
    public interface Columns {
        void fill(double[] column, int cellX, int cellZ);
    }

    /**
     * 1.16's {@code iterateNoiseColumn(x, z, states, stop)}: the height above the first block from the top that {@code stop} accepts (0: none), the
     * column's states into {@code states} (index y) when given. A state above 0 density is the default block, below the sea level the fluid.
     */
    public int iterateColumn(int x, int z, Columns columns, net.minecraft.world.level.block.state.BlockState block,
            net.minecraft.world.level.block.state.BlockState fluid, net.minecraft.world.level.block.state.BlockState[] states,
            java.util.function.Predicate<net.minecraft.world.level.block.state.BlockState> stop) {
        int cx = Math.floorDiv(x, cellWidth);
        int cz = Math.floorDiv(z, cellWidth);
        double fx = (double) Math.floorMod(x, cellWidth) / cellWidth;
        double fz = (double) Math.floorMod(z, cellWidth) / cellWidth;
        double[][] c = new double[4][cellCountY + 1];
        columns.fill(c[0], cx, cz);
        columns.fill(c[1], cx, cz + 1);
        columns.fill(c[2], cx + 1, cz);
        columns.fill(c[3], cx + 1, cz + 1);
        for (int cy = cellCountY - 1; cy >= 0; cy--) {
            for (int yy = cellHeight - 1; yy >= 0; yy--) {
                double d = Mth.lerp3((double) yy / cellHeight, fx, fz, c[0][cy], c[0][cy + 1], c[2][cy], c[2][cy + 1], c[1][cy], c[1][cy + 1],
                        c[3][cy], c[3][cy + 1]);
                int y = cy * cellHeight + yy;
                net.minecraft.world.level.block.state.BlockState state = baseState(d, y, block, fluid);
                if (states != null) states[y] = state;
                if (stop != null && stop.test(state)) return y + 1;
            }
        }
        return 0;
    }

    /** 1.16's {@code generateBaseState(density, y)}. */
    public net.minecraft.world.level.block.state.BlockState baseState(double density, int y, net.minecraft.world.level.block.state.BlockState block,
            net.minecraft.world.level.block.state.BlockState fluid) {
        if (density > 0.0) return block;
        if (y < seaLevel) return fluid;
        return net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
    }

    /** 1.16's surface noise value for a column ({@code buildSurfaceAndBedrock}): at a sixteenth of the position, the local x as y maximum, times 15. */
    public double surfaceNoise(int x, int z) {
        return surface.getSurfaceNoiseValue(x * 0.0625, z * 0.0625, 0.0625, (x & 15) * 0.0625) * 15.0;
    }

    public int cellWidth() {
        return cellWidth;
    }

    public int cellHeight() {
        return cellHeight;
    }

    public int cellCountY() {
        return cellCountY;
    }

    public int height() {
        return height;
    }

    public SimplexNoise island() {
        return island;
    }
}
