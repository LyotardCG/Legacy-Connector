package legacyconnector.v1_7_10.net.minecraft.world.gen;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Random;
import org.junit.jupiter.api.Test;

/** The noise the thickness of the ground comes from. The expected numbers were printed by the original 1.7.10 server's own class (seed 42, 4 octaves). */
class SurfaceNoise1710Test {
    private static final double EXACT = 1.0E-12D;

    @Test
    void aChunkHasTheOriginalsNoise() {
        double[] n = new NoiseGeneratorPerlin(new Random(42L), 4).func_151599_a(null, -576.0D, 672.0D, 16, 16, 0.0625D, 0.0625D, 1.0D);
        assertEquals(256, n.length);
        int[] at = {0, 1, 2, 16, 17, 100, 255};
        double[] original = {-0.2730525274286145D, -0.5140174232756076D, -0.729185216608184D, -0.5345144197750183D, -0.758256190363693D,
                -1.3431090680813316D, -2.92672045891959D};
        for (int i = 0; i < at.length; i++) assertEquals(original[i], n[at[i]], EXACT, "value " + at[i]);
    }

    @Test
    void sizesScalesFrequencyAndPersistenceCountAsInTheOriginal() {
        double[] n = new NoiseGeneratorPerlin(new Random(42L), 4).func_151600_a(null, -576.0D, 672.0D, 3, 2, 0.0625D, 0.03125D, 2.0D, 0.25D);
        assertArrayEquals(new double[] {28.038105301556033D, 27.982931100073237D, 27.922631351129944D, 28.381571756937117D, 28.299005353284105D,
                28.213700245075042D}, n, EXACT);
    }

    @Test
    void anArrayThatIsLargeEnoughIsClearedAndUsedAgain() {
        double[] old = new double[8];
        java.util.Arrays.fill(old, 5.0D);
        double[] n = new NoiseGeneratorPerlin(new Random(42L), 4).func_151600_a(old, -576.0D, 672.0D, 3, 2, 0.0625D, 0.03125D, 2.0D, 0.25D);
        assertSame(old, n);
        assertEquals(28.038105301556033D, n[0], EXACT);
        assertEquals(0.0D, n[7], 0.0D);
    }
}
