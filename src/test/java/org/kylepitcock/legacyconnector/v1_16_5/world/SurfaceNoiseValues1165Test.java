package org.kylepitcock.legacyconnector.v1_16_5.world;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * The surface noise value 1.16's noise generator passed to its surface builders, for a generator seeded with the world seed. The expected values
 * come from 1.16.5's own classes (OctavesNoiseGenerator and PerlinNoiseGenerator of the 1.16.5 jar, built in the generator's order: octaves -15..0
 * twice, -7..0, then -3..0, sampled as NoiseChunkGenerator.buildSurfaceAndBedrock does: getSurfaceNoiseValue(x/16, z/16, 1/16, localX/16) * 15).
 */
class SurfaceNoiseValues1165Test {
    private static final int[][] POINTS = {{0, 0}, {5, -7}, {123, 456}, {-1000, 333}, {77777, -4242}};

    @Test
    void simplexMatches116() {
        check(12345L, true, 2.7844217200541403, 2.9539476582341697, 2.2892174215993464, -0.8099114484709355, -1.9657762670837817);
        check(-987654321L, true, -1.2153872324064179, -0.6984830294796343, 1.0360385748881253, 1.6685557429228817, -1.9459093878805196);
    }

    @Test
    void perlinMatches116() {
        check(12345L, false, -3.606319736618474, -3.4569730493077415, 5.719413929748613, 2.5792590296679734, -1.4034473153403195);
        check(-987654321L, false, 1.5726351028028853, 0.9172420994993774, -0.43369059445832553, 0.023025139453190218, -3.2269029133116858);
    }

    private static void check(long seed, boolean simplex, double... expected) {
        SurfaceNoise1165 noise = SurfaceNoises1165.seeded(seed, simplex);
        for (int i = 0; i < POINTS.length; i++) {
            int x = POINTS[i][0], z = POINTS[i][1];
            double value = noise.getSurfaceNoiseValue(x * 0.0625D, z * 0.0625D, 0.0625D, (x & 15) * 0.0625D) * 15.0D;
            assertEquals(expected[i], value, 1e-9, (simplex ? "simplex" : "perlin") + " seed " + seed + " at " + x + "," + z);
        }
    }
}
