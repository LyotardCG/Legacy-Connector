package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

class TerrainLaneCheckTest {
    private static final int THREADS = 4;

    /** A generator of its own state only. */
    private static class Alone {
        private int scratch;

        int build(int x, int z) throws Exception {
            scratch = x * 31 + z;
            Thread.sleep(0, 100_000);
            return scratch * 17;
        }
    }

    /** Keeps the chunk it works on where every instance finds it, as biome singletons do. */
    private static final class Sharing extends Alone {
        private static volatile int chunk;

        @Override
        int build(int x, int z) throws Exception {
            chunk = x * 31 + z;
            Thread.sleep(1);
            return chunk * 17;
        }
    }

    /** Shares state only in a late step, which instances that start together all reach together with their own value written first. */
    private static final class SharingLate extends Alone {
        private static volatile int chunk;

        @Override
        int build(int x, int z) throws Exception {
            Thread.sleep(2);
            chunk = x * 31 + z;
            Thread.sleep(1);
            return chunk * 17;
        }
    }

    /** Its terrain depends on how many chunks all instances built before. */
    private static final class Counting extends Alone {
        private static final AtomicInteger BUILT = new AtomicInteger();

        @Override
        int build(int x, int z) {
            return x * 31 + z + BUILT.getAndIncrement();
        }
    }

    private static final class Failing extends Alone {
        @Override
        int build(int x, int z) throws Exception {
            if (Thread.currentThread().getName().contains("lane check")) throw new IllegalStateException("not on two threads");
            return super.build(x, z);
        }
    }

    private static final class CountingGate implements TerrainLaneCheck.Gate {
        final AtomicBoolean held = new AtomicBoolean();
        int slices;
        int most = Integer.MAX_VALUE;
        Runnable between = () -> { };

        @Override
        public boolean enter() {
            between.run();
            if (slices == most) return false;
            slices++;
            assertFalse(held.getAndSet(true));
            return true;
        }

        @Override
        public void leave() {
            assertTrue(held.getAndSet(false));
        }
    }

    private final CountingGate gate = new CountingGate();
    private final AtomicInteger running = new AtomicInteger(), mostRunning = new AtomicInteger(), built = new AtomicInteger();

    private TerrainLaneCheck.Outcome check(Alone first, Supplier<Alone> more, long limit) {
        return new TerrainLaneCheck<>(first, new TerrainLaneCheck.Generators<Alone>() {
            @Override
            public Alone create() {
                assertTrue(gate.held.get(), "an instance is made while real chunks may be built");
                return more.get();
            }

            @Override
            public int build(Alone generator, int x, int z) throws Exception {
                if (!gate.held.get()) throw new AssertionError("a test chunk is built while real chunks may be");
                assertTrue(generator != first);
                mostRunning.accumulateAndGet(running.incrementAndGet(), Math::max);
                try {
                    return generator.build(x, z);
                } finally {
                    running.decrementAndGet();
                    built.incrementAndGet();
                }
            }
        }, THREADS, limit).run(gate);
    }

    @Test
    void independentInstancesPassInShortSlices() {
        var outcome = check(new Alone(), Alone::new, 60_000);
        assertEquals(TerrainLaneCheck.Answer.SAME, outcome.answer(), outcome.why());
        assertEquals(3 * TerrainLaneCheck.CHUNKS, built.get()); // one reference, two rounds
        assertTrue(mostRunning.get() > 1, "nothing ran at once");
        assertTrue(gate.slices > TerrainLaneCheck.CHUNKS);
        assertFalse(gate.held.get());
    }

    @Test
    void sharedStateIsCaught() {
        assertEquals(TerrainLaneCheck.Answer.DIFFERENT, check(new Sharing(), Sharing::new, 60_000).answer());
        assertEquals(TerrainLaneCheck.Answer.DIFFERENT, check(new SharingLate(), SharingLate::new, 60_000).answer());
        assertEquals(TerrainLaneCheck.Answer.DIFFERENT, check(new Counting(), Counting::new, 60_000).answer());
        assertFalse(gate.held.get());
    }

    @Test
    void realChunksBetweenSlicesDoNotHideSharedState() {
        gate.between = () -> Sharing.chunk = 7;
        assertEquals(TerrainLaneCheck.Answer.DIFFERENT, check(new Sharing(), Sharing::new, 60_000).answer());
    }

    @Test
    void aSlowGeneratorIsLeftAlone() {
        var outcome = check(new Alone(), () -> new Alone() {
            @Override
            int build(int x, int z) throws Exception {
                Thread.sleep(10);
                return x + z;
            }
        }, 50);
        // the anonymous class is another one than the first's: refused before anything is built
        assertEquals(TerrainLaneCheck.Answer.IMPOSSIBLE, outcome.answer());
        class Slow extends Alone {
            @Override
            int build(int x, int z) throws Exception {
                Thread.sleep(10);
                return x + z;
            }
        }
        outcome = check(new Slow(), Slow::new, 50);
        assertEquals(TerrainLaneCheck.Answer.TOO_SLOW, outcome.answer());
        assertTrue(built.get() < 10, built.get() + " chunks");
        assertFalse(gate.held.get());
    }

    @Test
    void oneInstanceForAllOrNoneOrAFailureIsNoYes() {
        Alone only = new Alone();
        assertEquals(TerrainLaneCheck.Answer.IMPOSSIBLE, check(only, () -> only, 60_000).answer());
        assertEquals(TerrainLaneCheck.Answer.IMPOSSIBLE, check(only, () -> null, 60_000).answer());
        assertEquals(TerrainLaneCheck.Answer.IMPOSSIBLE, check(new Failing(), Failing::new, 60_000).answer());
        assertFalse(gate.held.get());
    }

    @Test
    void stopsWhenNoLongerWanted() {
        gate.most = 5;
        assertEquals(TerrainLaneCheck.Answer.CANCELLED, check(new Alone(), Alone::new, 60_000).answer());
        assertFalse(gate.held.get());
    }
}
