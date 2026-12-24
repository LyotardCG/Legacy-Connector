package org.kylepitcock.legacyconnector.v1_16_5.world;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.v1_16_5.newbiome.layer.Layer;
import org.kylepitcock.legacyconnector.v1_16_5.newbiome.layer.Layers;

/**
 * 1.16's noise terrain (row 94): the density columns and base heights 1.16.5 computed. The expected values were taken from 1.16.5's own noise classes
 * ({@code OctavesNoiseGenerator}, seeded by {@code SharedSeedRandom} in {@code NoiseChunkGenerator}'s order) and its {@code LayerUtil} overworld stack,
 * with {@code fillNoiseColumn}'s overworld formula and 1.16.5's biome depths and scales: same seeds, cells and sample grid.
 */
class NoiseTerrain1165Test {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static final int[][] CELLS = {{0, 0}, {3, -5}, {40, 17}, {-123, 88}, {1000, -2000}};
    private static final int[] INDICES = {0, 5, 10, 15, 20, 25, 32};

    private static NoiseTerrain1165 overworld(long seed) {
        return new NoiseTerrain1165(NoiseSettings1165.OVERWORLD, 256, 1, 2, 63, seed);
    }

    private static NoiseTerrain1165.Terrain layered(long seed, boolean large) {
        Layer layer = Layers.getDefaultLayer(seed, false, large ? 6 : 4, 4);
        return (x, z) -> NoiseTerrain1165.vanilla(layer.area.get(x, z));
    }

    private static void assertColumns(NoiseTerrain1165 terrain, NoiseTerrain1165.Terrain biomes, double[][] expected) {
        for (int c = 0; c < CELLS.length; c++) {
            double[] column = new double[terrain.cellCountY() + 1];
            terrain.fillNoiseColumn(column, CELLS[c][0], CELLS[c][1], biomes);
            for (int i = 0; i < INDICES.length; i++) {
                assertEquals(expected[c][i], column[INDICES[i]], 1e-9, "cell " + CELLS[c][0] + "," + CELLS[c][1] + " y " + INDICES[i]);
            }
        }
    }

    private static long heights(NoiseTerrain1165 terrain, NoiseTerrain1165.Terrain biomes, int[] first) {
        BlockState stone = Blocks.STONE.defaultBlockState();
        BlockState water = Blocks.WATER.defaultBlockState();
        NoiseTerrain1165.Columns columns = (column, x, z) -> terrain.fillNoiseColumn(column, x, z, biomes);
        long h = 1125899906842597L;
        int n = 0;
        for (int x = -2560; x < 2560; x += 370) {
            for (int z = -2560; z < 2560; z += 410) {
                int y = terrain.iterateColumn(x, z, columns, stone, water, null, s -> !s.isAir());
                if (n < first.length) assertEquals(first[n], y, "height " + n + " at " + x + "," + z);
                n++;
                h = 31 * h + y;
            }
        }
        return h;
    }

    @Test
    void columnsAndHeightsMatch1165() {
        NoiseTerrain1165 terrain = overworld(12345L);
        NoiseTerrain1165.Terrain biomes = layered(12345L, false);
        assertColumns(terrain, biomes, new double[][] {
                {472.7565792779286, 220.11411773988402, 24.765790356092225, -53.055237328385516, -128.69865784582592, -194.60916325356493, -10.0},
                {453.63716097562985, 200.38252507175724, 1.0656630398925024, -42.859304003899396, -97.91920244925839, -190.03495790060705, -10.0},
                {425.6111240892637, 237.52563551937666, 2.118717047196082, -63.25977954346226, -131.54174330506984, -204.81398914392636, -10.0},
                {677.1327778022385, 248.28710463644967, -45.351183709467904, -150.12797045184723, -233.01501321566698, -340.2553731126505, -10.0},
                {715.8697225681399, 289.661474111119, -23.93418236902501, -160.57449555956913, -248.1990089538584, -354.6686017188736, -10.0}});
        int[] first = {81, 63, 63, 63, 63, 74, 64, 72, 73, 69, 70, 72, 63, 68, 70, 63, 103, 63, 63, 64, 67, 87, 69, 72, 67, 63, 63, 70, 63, 72};
        assertEquals(8292107498234672821L, heights(terrain, biomes, first));
    }

    @Test
    void largeBiomesMatch1165() {
        NoiseTerrain1165 terrain = overworld(-987654321L);
        NoiseTerrain1165.Terrain biomes = layered(-987654321L, true);
        assertColumns(terrain, biomes, new double[][] {
                {499.4189290970203, -49.19364468100733, -206.52225748512885, -364.18251444652697, -539.1175021174575, -702.0267246531971, -10.0},
                {502.31863625796063, -43.20639858131244, -187.41067107005327, -320.1402298248978, -471.03449200134014, -706.6586941260057, -10.0},
                {514.1881816875474, -16.53146714052363, -169.39632465093476, -332.3521646270977, -487.19229537833843, -635.6821887576316, -10.0},
                {715.8919799459086, 71.0251300290891, -132.76876996317023, -290.12871036318074, -418.8114822342886, -605.3735758771492, -10.0},
                {442.0483631517053, 225.03080875878192, 9.359284026156054, -46.27307482209003, -111.55199167565085, -139.22752859302273, -10.0}});
        assertEquals(-1441758905993809012L, heights(terrain, biomes, new int[0]));
    }

    @Test
    void biomeWeightsAre1165s() {
        // 1.16.5: 10 / sqrt(dx^2 + dz^2 + 0.2) as floats; the centre and a corner
        assertEquals(22.36068F, NoiseTerrain1165.BIOME_WEIGHTS[12], 1e-5F);
        assertEquals(10.0F / net.minecraft.util.Mth.sqrt(8.2F), NoiseTerrain1165.BIOME_WEIGHTS[0], 0.0F);
    }

    @Test
    void foldedBiomesKeepTheirOwnTerrain() {
        // mountain_edge (20) and mountains (3) are one 1.21 biome; the number keeps them apart
        assertEquals(0.8F, NoiseTerrain1165.depth(NoiseTerrain1165.vanilla(20)));
        assertEquals(1.0F, NoiseTerrain1165.depth(NoiseTerrain1165.vanilla(3)));
        assertEquals(NoiseTerrain1165.NONE, NoiseTerrain1165.vanilla(200));
    }
}
