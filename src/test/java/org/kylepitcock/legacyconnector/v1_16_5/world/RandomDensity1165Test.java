package org.kylepitcock.legacyconnector.v1_16_5.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Loss row 51: 1.16's random density offset ({@code NoiseChunkGenerator.getRandomDensity}, checked against the 1.16.5 bytecode): the depth noise sampled
 * at 200 times the noise cell column, folded as 1.16 did, the same for every block of a cell column.
 */
class RandomDensity1165Test {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static DensityFunction.FunctionContext at(int x, int y, int z) {
        return new DensityFunction.SinglePointContext(x, y, z);
    }

    @Test
    void foldsTheDepthNoiseAs116() {
        PerlinNoise depth = RandomDensity1165.depthNoise(42L);
        for (int cx = -20; cx <= 20; cx += 5) {
            for (int cz = -20; cz <= 20; cz += 7) {
                double d0 = depth.getValue(cx * 200, 10.0, cz * 200, 1.0, 0.0, true);
                double d1 = d0 < 0.0 ? -d0 * 0.3 : d0;
                double d2 = d1 * 24.575625 - 2.0;
                double expected = d2 < 0.0 ? d2 * 0.009486607142857142 : Math.min(d2, 1.0) * 0.006640625;
                assertEquals(expected, RandomDensity1165.value(depth, cx, cz), 0.0);
                assertTrue(expected >= -2.0 * 0.009486607142857142 && expected <= 0.006640625);
            }
        }
    }

    @Test
    void oneValuePerCellColumn() {
        // no server: the world seed reads as 0
        RandomDensity1165 f = new RandomDensity1165(8);
        PerlinNoise depth = RandomDensity1165.depthNoise(0L);
        assertEquals(RandomDensity1165.value(depth, -1, 2), f.compute(at(-1, 70, 16)), 0.0);
        assertEquals(f.compute(at(-8, 0, 16)), f.compute(at(-1, 255, 23)), 0.0, "one cell column, any height");
        assertEquals(RandomDensity1165.value(depth, 3, -4), f.compute(at(24, 5, -32)), 0.0);
    }
}
