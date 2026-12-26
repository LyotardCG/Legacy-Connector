package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.client.renderer.EntityRenderer;
import org.junit.jupiter.api.Test;
import testmod1710.RainRenderer1710;

/** Which renderers draw the rain themselves. That the modern weather runs inside the override needs a client. */
class LegacyRain1710Test {
    @Test
    void onlyAnOverrideTakesTheRainOver() {
        assertTrue(LegacyRendererOverrides.overridesRain(RainRenderer1710.class));
        assertTrue(LegacyRendererOverrides.overridesRain(RainRenderer1710.Heir.class));
        assertFalse(LegacyRendererOverrides.overridesRain(RainRenderer1710.Other.class));
        assertFalse(LegacyRendererOverrides.overridesRain(EntityRenderer.class));
    }

    @Test
    void theOffsetsAreTheOldTable() throws Exception {
        var make = EntityRenderer.class.getDeclaredMethod("mcc$rainOffsetTable");
        make.setAccessible(true);
        float[][] offsets = (float[][]) make.invoke(null);
        assertEquals(1024, offsets[0].length);
        // column 19, row 20: 3 east and 4 south of the camera
        int at = 20 << 5 | 19;
        assertEquals(-0.8F, offsets[0][at], 1.0E-6F);
        assertEquals(0.6F, offsets[1][at], 1.0E-6F);
    }
}
