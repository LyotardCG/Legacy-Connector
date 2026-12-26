package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Random;
import org.junit.jupiter.api.Test;

/** A terrain run in the middle of a population leaves the population's random numbers where they were ({@link OwnRandoms}). */
class OwnRandomsTest {
    /** As the generators of 1.7.10 to 1.12.2 are written: one random for the terrain and the population. */
    static class Generator {
        private final Random rand = new Random(1);

        long terrain(int x, int z) {
            rand.setSeed(x * 341873128712L + z * 132897987541L);
            return rand.nextLong();
        }

        void startPopulate(int x, int z) {
            rand.setSeed(x * 31L + z);
        }

        Random random() {
            return rand;
        }
    }

    static final class ModGenerator extends Generator {
        Random none;
        static Random shared = new Random(5);
    }

    @Test void thePopulationGoesOnWithTheSameNumbers() {
        for (Generator g : new Generator[] {new Generator(), new ModGenerator()}) {
            g.startPopulate(3, 4);
            long first = g.random().nextLong(), second = g.random().nextLong();
            g.startPopulate(3, 4);
            Random own = g.random();
            assertEquals(first, own.nextLong());
            long expected = new Generator().terrain(5, 4);
            assertEquals(expected, OwnRandoms.run(g, 9L, () -> g.terrain(5, 4)));
            assertSame(own, g.random());
            assertEquals(second, own.nextLong());
        }
    }

    @Test void aFailedTerrainRunGivesTheRandomBack() {
        Generator g = new Generator();
        Random own = g.random();
        assertThrows(IllegalStateException.class, () -> OwnRandoms.run(g, 1L, () -> {
            g.terrain(1, 1);
            throw new IllegalStateException();
        }));
        assertSame(own, g.random());
    }

    /** A generator that does not seed its random for the terrain gets the same numbers each time. */
    @Test void anUnseededTerrainRunIsRepeatable() {
        ModGenerator g = new ModGenerator();
        Random shared = ModGenerator.shared;
        long a = OwnRandoms.run(g, 7L, () -> g.random().nextLong());
        long b = OwnRandoms.run(g, 7L, () -> g.random().nextLong());
        assertEquals(a, b);
        assertSame(shared, ModGenerator.shared);
    }
}
