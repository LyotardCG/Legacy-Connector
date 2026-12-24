package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import org.junit.jupiter.api.Test;

/**
 * 1.18.2's {@code Level.random} was a thread-safe {@code java.util.Random}; a 1.21.1 level's random belongs to its thread (C2ME rejects any other
 * thread: a spawn handler drawing from it while world generation placed a structure's mobs failed the chunk and hung the server). Off the level's
 * thread the {@code Random} view draws from a random of the calling thread and never touches the level's.
 */
class Random1182LevelThreadTest {
    /** A level's random as C2ME guards it: any use from this test counts as another thread. */
    private static final class OtherThreadsRandom implements RandomSource {
        @Override
        public RandomSource fork() {
            throw new java.util.ConcurrentModificationException("accessed from a different thread");
        }

        @Override
        public PositionalRandomFactory forkPositional() {
            throw new java.util.ConcurrentModificationException("accessed from a different thread");
        }

        @Override
        public void setSeed(long seed) {
            throw new java.util.ConcurrentModificationException("accessed from a different thread");
        }

        @Override
        public int nextInt() {
            throw new java.util.ConcurrentModificationException("accessed from a different thread");
        }

        @Override
        public int nextInt(int bound) {
            throw new java.util.ConcurrentModificationException("accessed from a different thread");
        }

        @Override
        public long nextLong() {
            throw new java.util.ConcurrentModificationException("accessed from a different thread");
        }

        @Override
        public boolean nextBoolean() {
            throw new java.util.ConcurrentModificationException("accessed from a different thread");
        }

        @Override
        public float nextFloat() {
            throw new java.util.ConcurrentModificationException("accessed from a different thread");
        }

        @Override
        public double nextDouble() {
            throw new java.util.ConcurrentModificationException("accessed from a different thread");
        }

        @Override
        public double nextGaussian() {
            throw new java.util.ConcurrentModificationException("accessed from a different thread");
        }
    }

    @Test
    void offTheLevelsThreadTheViewDrawsFromTheCallingThreadsRandom() {
        RandomSource level = new OtherThreadsRandom();
        var view = new Random1182.AsRandom(level, () -> false);
        int n = view.nextInt(10);
        assertTrue(n >= 0 && n < 10);
        view.nextDouble();
        view.nextBoolean();
        view.setSeed(42L);
        // handed back to a Minecraft method off the level's thread: the calling thread's random, not the level's
        assertNotSame(level, Random1182.source(view));
    }

    @Test
    void onTheLevelsThreadTheViewIsTheLevelsRandom() {
        RandomSource level = RandomSource.create(7L);
        RandomSource same = RandomSource.create(7L);
        var view = new Random1182.AsRandom(level, () -> true);
        assertEquals(same.nextInt(100), view.nextInt(100));
        assertSame(level, Random1182.source(view));
    }
}
