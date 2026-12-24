package org.kylepitcock.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LegacyOptionValuesTest {
    private static final int FABULOUS = 2;

    @BeforeEach
    void clean() {
        LegacyOptionValues.reset();
    }

    @Test
    void saveAndRestoreKeepsFabulous() {
        int mode = FABULOUS;
        mode = LegacyOptionValues.graphicsMode(false, mode);
        assertEquals(LegacyOptionValues.FAST, mode);
        mode = LegacyOptionValues.graphicsMode(true, mode);
        assertEquals(FABULOUS, mode);
    }

    @Test
    void trueKeepsAnyNonFastMode() {
        assertEquals(FABULOUS, LegacyOptionValues.graphicsMode(true, FABULOUS));
        assertEquals(LegacyOptionValues.FANCY, LegacyOptionValues.graphicsMode(true, LegacyOptionValues.FANCY));
        assertEquals(LegacyOptionValues.FANCY, LegacyOptionValues.graphicsMode(true, LegacyOptionValues.FAST), "fast to fancy by default");
    }

    @Test
    void gammaIsClampedNotReset() {
        assertEquals(1.0, LegacyOptionValues.gamma(100.0F), "a fullbright mod gets the brightest the option allows");
        assertEquals(0.0, LegacyOptionValues.gamma(-1.0F));
        assertEquals(0.0, LegacyOptionValues.gamma(Float.NaN));
        assertEquals(0.25, LegacyOptionValues.gamma(0.25F), 1e-6);
    }

    @Test
    void fovIsClamped() {
        assertEquals(110, LegacyOptionValues.fov(150.0F));
        assertEquals(30, LegacyOptionValues.fov(10.0F));
        assertEquals(30, LegacyOptionValues.fov(Float.NaN));
        assertEquals(90, LegacyOptionValues.fov(90.7F));
    }
}
