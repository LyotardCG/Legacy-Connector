package org.kylebeep.legacyconnector.v1_7_10.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The faint rim of a sky dome is drawn when the mod turned the alpha test off for it, and cut only by the default test. */
class SkyCutoff1710Test {
    private static final int GL_GREATER = 516, GL_ALWAYS = 519;

    @Test
    void theDefaultTestIsTheShadersOwn() {
        assertTrue(LegacyFixedFunction.skyCutoffSame(GL_GREATER, 0.1F));
    }

    @Test
    void noTestOrALowerOneKeepsFaintPixels() {
        assertFalse(LegacyFixedFunction.skyCutoffSame(GL_ALWAYS, 0.1F), "GL_ALPHA_TEST off: the fog domes");
        assertFalse(LegacyFixedFunction.skyCutoffSame(GL_GREATER, 0.0F), "the rift's overlay");
        assertFalse(LegacyFixedFunction.skyCutoffSame(GL_GREATER, 0.5F), "a stricter test drops more");
    }
}
