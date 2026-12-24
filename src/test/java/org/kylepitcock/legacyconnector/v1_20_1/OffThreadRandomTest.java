package org.kylepitcock.legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import org.junit.jupiter.api.Test;

/**
 * The client level's random as legacy game event handlers see it: the level's own random everywhere, except in a legacy handler that runs on a
 * thread Forge never ran it on (a search tree tooltip worker), which gets a random of its own thread instead of one that is checked per owner thread.
 */
class OffThreadRandomTest {
    /** A random that fails off the thread that made it, like a performance mod's checked level random. */
    private static final class OwnerChecked implements RandomSource {
        final Thread owner = Thread.currentThread();
        int calls;

        private void check() {
            if (Thread.currentThread() != owner) throw new IllegalStateException("random accessed from a different thread");
            calls++;
        }

        public RandomSource fork() { check(); return this; }
        public PositionalRandomFactory forkPositional() { check(); return null; }
        public void setSeed(long seed) { check(); }
        public int nextInt() { check(); return 7; }
        public int nextInt(int bound) { check(); return 3; }
        public long nextLong() { check(); return 7L; }
        public boolean nextBoolean() { check(); return true; }
        public float nextFloat() { check(); return 0.5f; }
        public double nextDouble() { check(); return 0.5; }
        public double nextGaussian() { check(); return 0; }
    }

    private static Throwable onWorker(Runnable r) throws InterruptedException {
        AtomicReference<Throwable> failure = new AtomicReference<>();
        Thread t = new Thread(() -> {
            try {
                r.run();
            } catch (Throwable e) {
                failure.set(e);
            }
        });
        t.start();
        t.join();
        return failure.get();
    }

    @Test
    void ownerThreadGetsTheLevelsRandom() {
        OwnerChecked level = new OwnerChecked();
        OffThreadRandom random = new OffThreadRandom(level, Thread.currentThread());
        assertEquals(3, random.nextInt(25));
        assertEquals(1, level.calls);
    }

    @Test
    void aLegacyHandlerOffTheMainThreadGetsItsOwnRandom() throws InterruptedException {
        OwnerChecked level = new OwnerChecked();
        OffThreadRandom random = new OffThreadRandom(level, Thread.currentThread());
        assertNull(onWorker(() -> {
            assertTrue(LegacyThreads.enter(), "a plain worker is not a thread Forge fired game events on");
            try {
                assertTrue(LegacyThreads.inOffThreadHandler());
                int v = random.nextInt(25);
                assertTrue(v >= 0 && v < 25);
            } finally {
                LegacyThreads.exit();
            }
            assertFalse(LegacyThreads.inOffThreadHandler());
        }));
        assertEquals(0, level.calls, "the level's random was not touched off its thread");
    }

    @Test
    void otherCodeOffTheMainThreadIsUnchanged() throws InterruptedException {
        OwnerChecked level = new OwnerChecked();
        OffThreadRandom random = new OffThreadRandom(level, Thread.currentThread());
        Throwable failure = onWorker(() -> random.nextInt(25));
        assertTrue(failure instanceof IllegalStateException, "a modern caller off the thread meets the level's own random, as without the layer");
    }
}
