package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.PositionColorTexClient1201;

/**
 * A 1.16 Tessellator draw outside any render type gets the core program 1.17+ code uses with its format ({@code Render1165.begin}). 1.16's
 * {@code POSITION_COLOR_TEX} is the layer's format in 1.20.1's element order (position, colour, uv): without a program of its own the draw kept
 * whatever program was current, loaded with another attribute order (SecurityCraft's frame showed its camera feed in wrong colours).
 */
class Render1165ShaderForTest {
    @Test
    void positionColorTexHasItsOwnProgram() {
        assertNotNull(Render1165.shaderFor(PositionColorTexClient1201.FORMAT));
    }
}
