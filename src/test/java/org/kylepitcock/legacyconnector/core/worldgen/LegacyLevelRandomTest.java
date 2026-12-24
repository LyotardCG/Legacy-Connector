package org.kylepitcock.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.SingleThreadedRandomSource;
import org.junit.jupiter.api.Test;

/**
 * A level's random drawn from inside a hosted legacy mod's feature on a generation thread goes to a random of that thread (a java.util.Random up to
 * 1.18.2 was safe there); on the server thread, and outside legacy features, every draw goes to the level's own random, so its owner checks stay.
 */
class LegacyLevelRandomTest {
    /** A level random that, like C2ME's checked one, refuses draws once told it is off its thread. */
    static final class Checked extends SingleThreadedRandomSource {
        boolean offThread;

        Checked() {
            super(1L);
        }

        @Override
        public int next(int bits) {
            if (offThread) throw new java.util.ConcurrentModificationException("drawn off the server thread");
            return super.next(bits);
        }
    }

    @Test
    void insideALegacyFeatureOffTheServerThreadDrawsGoToTheThreadsRandom() {
        Checked own = new Checked();
        own.offThread = true;
        LegacyLevelRandom r = new LegacyLevelRandom(own, () -> false);
        LegacyFeatureGuard.enter();
        try {
            assertNotSame(own, r.current());
            r.nextInt(10);
            r.nextFloat();
            r.nextGaussian();
        } finally {
            LegacyFeatureGuard.exit();
        }
    }

    @Test
    void outsideLegacyFeaturesDrawsStayOnTheLevelsRandom() {
        Checked own = new Checked();
        own.offThread = true;
        LegacyLevelRandom r = new LegacyLevelRandom(own, () -> false);
        assertSame(own, r.current());
        assertThrows(java.util.ConcurrentModificationException.class, () -> r.nextInt(10));
    }

    @Test
    void onTheServerThreadDrawsStayOnTheLevelsRandomEvenInsideALegacyFeature() {
        RandomSource own = RandomSource.create(5L);
        LegacyLevelRandom r = new LegacyLevelRandom(own, () -> true);
        LegacyFeatureGuard.enter();
        try {
            assertSame(own, r.current());
        } finally {
            LegacyFeatureGuard.exit();
        }
        LegacyFeatureGuard.exit(); // an unmatched exit does not go below zero
        org.junit.jupiter.api.Assertions.assertFalse(LegacyFeatureGuard.inLegacyFeature());
    }
}
