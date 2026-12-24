package org.kylepitcock.legacyconnector.v1_16_5.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.core.glsl.ExpFogSource;

/**
 * 1.16 fog calls made by a fog event listener end up in the event (the range {@code endFog} answers is what the event then carries); for the core
 * shaders exponential fog becomes the linear fog that looks like it, while the equation and density stay GL state for the fixed-function programs and
 * {@code gl_Fog}. The event itself needs a running client, so the test drives the two ends of it directly.
 */
class GlStateFog1165Test {
    @Test
    void exponentialFogOfAListenerBecomesTheEventsLinearRange() {
        GlState1165.beginFog(10.0F, 200.0F);
        GlState1165.fogMode(FogMode1165.EXP2);
        GlState1165.fogDensity(0.05F);
        assertArrayEquals(new float[] {ExpFogSource.MARK_EXP2, 40.0F}, GlState1165.endFog(), 1.0E-4F);

        GlState1165.beginFog(10.0F, 200.0F);
        assertEquals(FogMode1165.LINEAR.value, GlState1165.fogEquation(), "every frame starts linear, as 1.16's setupFog set it");
        GlState1165.fogi(0x0B65, 0x0800); // GL_FOG_MODE, GL_EXP
        GlState1165.fog(0x0B62, new float[] {0.1F}); // GL_FOG_DENSITY
        assertArrayEquals(new float[] {ExpFogSource.MARK_EXP, 39.0F}, GlState1165.endFog(), 1.0E-4F);
    }

    @Test
    void linearCallsKeepTheirRangeAndAnUntouchedEventStaysVanillas() {
        GlState1165.beginFog(10.0F, 200.0F);
        GlState1165.fogEnd(64.0F);
        assertArrayEquals(new float[] {10.0F, 64.0F}, GlState1165.endFog(), "the start vanilla had set is kept");

        GlState1165.beginFog(10.0F, 200.0F);
        assertNull(GlState1165.endFog(), "no listener set fog: vanilla's own");

        GlState1165.beginFog(10.0F, 200.0F);
        GlState1165.fogMode(FogMode1165.EXP);
        GlState1165.fogDensity(0.0F);
        float[] none = GlState1165.endFog();
        assertTrue(none[0] > 1.0E5F, "density 0: no fog");

        assertNull(GlState1165.endFog(), "outside the event nothing is pending");
    }

    @Test
    void equationAndDensityStayGlState() {
        GlState1165.beginFog(10.0F, 200.0F);
        GlState1165.fogMode(FogMode1165.EXP);
        GlState1165.fogDensity(0.02F);
        assertEquals(GlState1165.GL_EXP, GlState1165.fogEquation());
        assertEquals(0.02F, GlState1165.fogDensityValue());
        assertArrayEquals(new float[] {10.0F, 200.0F}, GlState1165.linearRange(), "gl_Fog keeps the linear parameters under an exponential equation");
        GlState1165.endFog();
    }

    /** Forge 36's setupFog, on a cancelled FogDensity, only set the density: equation and range are what GL held before, or what a listener set. */
    @Test
    void cancelledDensityEventKeepsThePreviousEquationAndRange() {
        // a previous setup that ended in exponential fog: the density event's value applies to it
        GlState1165.beginFog(10.0F, 200.0F);
        GlState1165.fogMode(FogMode1165.EXP2);
        GlState1165.endFog();
        GlState1165.beginFog(20.0F, 300.0F);
        GlState1165.densityFromEvent(0.05F);
        assertEquals(GlState1165.GL_EXP2, GlState1165.fogEquation(), "the equation before this setup stays");
        assertEquals(0.05F, GlState1165.fogDensityValue());
        assertArrayEquals(new float[] {ExpFogSource.MARK_EXP2, 40.0F}, GlState1165.endFog(), 1.0E-4F);

        // a previous linear setup: the density changes nothing, the previous range stays (not this setup's vanilla range)
        GlState1165.beginFog(10.0F, 200.0F);
        GlState1165.fogMode(FogMode1165.LINEAR);
        GlState1165.fogEnd(64.0F);
        GlState1165.endFog();
        GlState1165.beginFog(20.0F, 300.0F);
        GlState1165.densityFromEvent(0.05F);
        assertEquals(FogMode1165.LINEAR.value, GlState1165.fogEquation());
        assertArrayEquals(new float[] {10.0F, 64.0F}, GlState1165.endFog());

        // what the event's listener set itself is kept
        GlState1165.beginFog(20.0F, 300.0F);
        GlState1165.fogMode(FogMode1165.EXP);
        GlState1165.densityFromEvent(0.05F);
        assertEquals(GlState1165.GL_EXP, GlState1165.fogEquation(), "an equation a listener set is kept");
        assertArrayEquals(new float[] {ExpFogSource.MARK_EXP, 78.0F}, GlState1165.endFog(), 1.0E-3F);

        // leave the shared state linear for the other tests
        GlState1165.beginFog(10.0F, 200.0F);
        GlState1165.fogMode(FogMode1165.LINEAR);
        GlState1165.endFog();
    }

    /**
     * 1.16.5 set no fog (exp2, density 0) before every frame and after the level, so the first fog setup of a frame starts from it: a density event
     * cancelled there draws exp2 fog of its density, and an untouched setup is vanilla's.
     */
    @Test
    void eachFrameStartsWithoutFog() {
        GlState1165.noFog();
        assertEquals(GlState1165.GL_EXP2, GlState1165.fogEquation());
        assertEquals(0.0F, GlState1165.fogDensityValue());
        GlState1165.beginFog(20.0F, 300.0F);
        GlState1165.densityFromEvent(0.05F);
        assertEquals(GlState1165.GL_EXP2, GlState1165.fogEquation(), "the frame's no-fog equation stays");
        assertArrayEquals(new float[] {ExpFogSource.MARK_EXP2, 40.0F}, GlState1165.endFog(), 1.0E-4F);

        GlState1165.noFog();
        GlState1165.beginFog(20.0F, 300.0F);
        assertEquals(FogMode1165.LINEAR.value, GlState1165.fogEquation(), "vanilla's linear setup");
        assertNull(GlState1165.endFog(), "untouched: vanilla's own fog");

        // density 0 (the no-fog state, a density event's 0): no fog
        GlState1165.noFog();
        GlState1165.beginFog(20.0F, 300.0F);
        GlState1165.densityFromEvent(0.0F);
        assertTrue(GlState1165.endFog()[0] > 1.0E5F);

        GlState1165.beginFog(10.0F, 200.0F);
        GlState1165.fogMode(FogMode1165.LINEAR);
        GlState1165.endFog();
    }
}
