package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.glsl.ExpFogSource;
import org.kylebeep.legacyconnector.v1_7_10.client.LegacyFog;

/** The fog inside water: GL's exponential equation with 1.12.2's densities, not a straight line that ends where it is nearly opaque. */
class WaterFog1122Test {
    @AfterEach
    void reset() {
        LegacyFog.begin();
        LegacyFog.end();
    }

    /** What of a colour is left at the distance, as the rewritten shader function works it out from the range. */
    private static double left(float[] range, double distance) {
        boolean exp2 = range[0] < -1.5E-6F;
        double z = (exp2 ? ExpFogSource.END_EXP2 : ExpFogSource.END_EXP) / range[1] * distance;
        return Math.exp(exp2 ? -z * z : -z);
    }

    @Test
    void aFogEventsDensityIsDrawnByGlsEquation() {
        LegacyFog.begin(); // a handler that sets no mode: GL_EXP
        assertEquals(Math.exp(-0.4 * 3), left(LegacyFog.expRange(0.4F), 3), 1.0E-5);
        LegacyFog.mode = LegacyFog.GL_EXP;
        assertEquals(Math.exp(-0.4 * 3), left(LegacyFog.expRange(0.4F), 3), 1.0E-5);
        LegacyFog.mode = LegacyFog.GL_EXP2;
        assertEquals(Math.exp(-1.44), left(LegacyFog.expRange(0.4F), 3), 1.0E-5);
    }

    @Test
    void waterIsClearerWithRespirationAndWaterBreathing() {
        assertEquals(0.1F, Fluids1122.waterDensity(false, 0), 1.0E-6F);
        assertEquals(0.07F, Fluids1122.waterDensity(false, 1), 1.0E-6F);
        assertEquals(0.01F, Fluids1122.waterDensity(false, 3), 1.0E-6F);
        assertEquals(0.01F, Fluids1122.waterDensity(true, 0), 1.0E-6F);
    }
}
