package org.kylepitcock.legacyconnector.v1_16_5.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * A 1.16 mod's raw {@code glEnable}/{@code glDisable} of a capability the core profile lacks (PneumaticCraft's GL_LINE_STIPPLE, GL_ALPHA_TEST,
 * GL_LIGHTING, GL_TEXTURE_2D, ...) is the layer's, never GL's (GL_INVALID_ENUM there), and {@code glIsEnabled} answers it.
 */
class RawGlCaps1165Test {
    private static final int GL_LINE_STIPPLE = 0x0B24, GL_ALPHA_TEST = 0x0BC0, GL_LIGHT3 = 0x4003, GL_TEXTURE_2D = 0x0DE1, GL_MAP2_VERTEX_3 = 0x0DB7;
    private static final int GL_BLEND = 0x0BE2, GL_DEPTH_TEST = 0x0B71, GL_LINE_SMOOTH = 0x0B20;

    @Test
    void fixedFunctionCapabilitiesAreTheLayers() {
        for (int cap : new int[] {GL_LINE_STIPPLE, GL_ALPHA_TEST, GL_LIGHT3, GL_TEXTURE_2D, GL_MAP2_VERTEX_3}) {
            assertTrue(RawGl1165.fixedFunctionCap(cap), Integer.toHexString(cap));
            assertTrue(RawGl1165.fixedFunction(cap, true));
            assertTrue(RawGl1165.glIsEnabled(cap), "remembered on: " + Integer.toHexString(cap));
            assertTrue(RawGl1165.fixedFunction(cap, false));
            assertFalse(RawGl1165.glIsEnabled(cap), "remembered off: " + Integer.toHexString(cap));
        }
    }

    @Test
    void coreCapabilitiesStayGls() {
        for (int cap : new int[] {GL_BLEND, GL_DEPTH_TEST, GL_LINE_SMOOTH}) {
            assertFalse(RawGl1165.fixedFunctionCap(cap), Integer.toHexString(cap));
            assertFalse(RawGl1165.fixedFunction(cap, true), Integer.toHexString(cap));
        }
    }
}
