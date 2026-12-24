package org.kylepitcock.legacyconnector.v1_18_2.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import net.minecraft.util.CubicSpline;
import net.minecraft.util.ToFloatFunction;
import org.junit.jupiter.api.Test;

/** {@code new TerrainShaper(CubicSpline.constant(..) x3)} as Twilight Forest builds its dimensions' shapers. */
class TerrainShaper1182CtorTest {
    @Test
    void constantSplinesGiveAConstantShaper() {
        TerrainShaper1182 shaper = new TerrainShaper1182(CubicSpline.constant(-0.45F), CubicSpline.constant(10F), CubicSpline.constant(0F));
        assertEquals(TerrainShaper1182.CONSTANT, shaper.kind());
        assertEquals(-0.45F, shaper.constantOffset());
        assertEquals(10F, shaper.constantFactor());
        assertEquals(0F, shaper.constantJaggedness());
    }

    @Test
    void aVaryingSplineIsRefusedClearly() {
        CubicSpline<Float, ToFloatFunction<Float>> varying = CubicSpline.builder(ToFloatFunction.IDENTITY)
                .addPoint(-1F, 0F).addPoint(1F, 1F).build();
        assertThrows(UnsupportedOperationException.class,
                () -> new TerrainShaper1182(varying, CubicSpline.constant(1F), CubicSpline.constant(0F)));
    }
}
