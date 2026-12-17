package org.kylepitcock.legacyconnector.v1_7_10.dimension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.world.WorldProvider;
import org.junit.jupiter.api.Test;

/** A 1.7.10 provider's own clock decides the modern level's sun angle and moon, and only when it overrides them. */
class DimensionTime1710Test {
    /** A dimension with a 48000-tick day and its own moon, as LOTR's Middle-earth provider. */
    static class LongDayProvider extends WorldProvider {
        @Override
        public float calculateCelestialAngle(long time, float partial) {
            return ((int) (time % 48000L) + partial) / 48000.0F;
        }

        @Override
        public int getMoonPhase(long time) {
            return (int) (time / 48000L) % 8;
        }

        @Override
        public void resetRainAndThunder() {}
    }

    /** A subclass of such a provider still counts as overriding (LOTRWorldProviderMiddleEarth extends LOTRWorldProvider). */
    static class SubProvider extends LongDayProvider {}

    static class VanillaLikeProvider extends WorldProvider {}

    @Test
    void overrideDetectionWalksSuperclassesUpToTheShim() {
        assertTrue(DimensionTime1710.overridesCelestialAngle(new SubProvider()));
        assertTrue(DimensionTime1710.overridesMoonPhase(new SubProvider()));
        assertTrue(DimensionTime1710.declares(SubProvider.class, "resetRainAndThunder"));
        assertFalse(DimensionTime1710.overridesCelestialAngle(new VanillaLikeProvider()));
        assertFalse(DimensionTime1710.overridesMoonPhase(new VanillaLikeProvider()));
        assertFalse(DimensionTime1710.declares(VanillaLikeProvider.class, "resetRainAndThunder"));
        assertFalse(DimensionTime1710.overridesCelestialAngle(null));
    }

    @Test
    void overridingProviderDecidesAngleAndMoonForItsOwnClock() {
        WorldProvider p = new SubProvider();
        // 36000 ticks into a 48000-tick day: three quarters, whatever the modern 24000-tick curve said
        assertEquals(0.75F, DimensionTime1710.celestialAngle(p, 36000L, 0F, 0.123F), 1e-6);
        assertEquals(0.75F, DimensionTime1710.celestialAngle(p, 48000L * 5 + 36000L, 0F, 0.123F), 1e-6);
        assertEquals(5, DimensionTime1710.moonPhase(p, 48000L * 5 + 1, 2));
    }

    @Test
    void providerKeepingVanillaTimeLeavesTheModernAnswer() {
        WorldProvider p = new VanillaLikeProvider();
        assertEquals(0.123F, DimensionTime1710.celestialAngle(p, 36000L, 0F, 0.123F));
        assertEquals(2, DimensionTime1710.moonPhase(p, 48000L * 5, 2));
    }

    @Test
    void unusableAngleFallsBackToTheModernOne() {
        WorldProvider p = new LongDayProvider() {
            @Override
            public float calculateCelestialAngle(long time, float partial) {
                return Float.NaN;
            }
        };
        assertEquals(0.4F, DimensionTime1710.celestialAngle(p, 1L, 0F, 0.4F));
    }
}
