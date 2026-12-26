package legacyconnector.v1_7_10.codechicken.lib;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_7_10.codechicken.lib.lighting.LC;
import legacyconnector.v1_7_10.codechicken.lib.vec.Vector3;
import org.junit.jupiter.api.Test;

/** CodeChickenLib's light coordinates: which side's samples a vertex uses and how much of each corner. */
class LightCoordinateTest {
    private static float[] weights(LC lc) {
        return new float[] {lc.fa, lc.fb, lc.fc, lc.fd};
    }

    @Test
    void aCornerOfTheFaceUsesOneSample() {
        // bottom and top: across south (z) and east (x)
        assertArrayEquals(new float[] {1, 0, 0, 0}, weights(new LC().compute(new Vector3(0, 0, 0), 0)));
        assertArrayEquals(new float[] {0, 1, 0, 0}, weights(new LC().compute(new Vector3(1, 0, 0), 0)));
        assertArrayEquals(new float[] {0, 0, 1, 0}, weights(new LC().compute(new Vector3(0, 0, 1), 0)));
        assertArrayEquals(new float[] {0, 0, 0, 1}, weights(new LC().compute(new Vector3(1, 1, 1), 1)));
        assertArrayEquals(new float[] {0.25F, 0.25F, 0.25F, 0.25F}, weights(new LC().compute(new Vector3(0.5, 1, 0.5), 1)));
    }

    @Test
    void aFaceInsideTheBlockTakesTheInnerSide() {
        assertEquals(1, new LC().compute(new Vector3(0, 1, 0), 1).side);
        assertEquals(7, new LC().compute(new Vector3(0, 0.5, 0), 1).side);
        assertEquals(4, new LC().compute(new Vector3(0, 0.5, 0), new Vector3(-1, 0, 0)).side);
        assertEquals(12, new LC().compute(new Vector3(0, 0, 0), new Vector3(0.7, 0.7, 0)).side);
        assertEquals(3, new LC().computeO(new Vector3(0, 0, 0.5), 3).side);
    }

    @Test
    void theOldStaticFactoriesGiveTheSame() {
        Vector3 v = new Vector3(0.25, 1, 0.5);
        LC old = legacyconnector.v1_6_4.facade.codechicken.lib.lighting.LC.mcc$legacy$computeO(v, 1);
        assertArrayEquals(weights(new LC().computeO(v, 1)), weights(old));
        assertEquals(1, old.side);
    }
}
