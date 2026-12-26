package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Random;
import org.junit.jupiter.api.Test;

/** A chunk's terrain is the same whatever was made before it, also from a generator that never seeds its random ({@link TerrainRandom}). */
class TerrainRandomTest {
    private static final long WORLD = 1710L;

    /** Draws its rooms from the random as it is; the noise is made on the first chunk. */
    static class Rooms {
        Random random = new Random(WORLD);
        long noise;
        int calls;

        long terrain(int x, int z) {
            calls++;
            if (noise == 0) noise = random.nextLong();
            return noise ^ random.nextInt(1 << 20);
        }
    }

    static class Seeding extends Rooms {
        @Override
        long terrain(int x, int z) {
            random.setSeed(x * 341873128712L + z * 132897987541L);
            return super.terrain(x, z);
        }
    }

    private static long chunk(TerrainRandom state, Rooms g, int x, int z) {
        return state.terrain(g, TerrainRandom.seed(WORLD, x, z), () -> g.terrain(x, z));
    }

    @Test void theOrderOfTheChunksDoesNotMatter() {
        Rooms one = new Rooms(), two = new Rooms();
        TerrainRandom first = new TerrainRandom(), second = new TerrainRandom();
        long a = chunk(first, one, 1, 1), b = chunk(first, one, 2, 1), c = chunk(first, one, 3, 1);
        assertEquals(c, chunk(second, two, 3, 1));
        assertEquals(a, chunk(second, two, 1, 1));
        assertEquals(b, chunk(second, two, 2, 1));
        assertNotEquals(a, b);
        assertEquals(new Random(WORLD).nextLong(), one.noise, "the noise is the mod's own, not the first chunk's");
    }

    @Test void aPredictedChunkIsTheRealOne() {
        Rooms g = new Rooms();
        TerrainRandom state = new TerrainRandom();
        chunk(state, g, 0, 0);
        long predicted = OwnRandoms.run(g, TerrainRandom.seed(WORLD, 5, -7), () -> g.terrain(5, -7));
        assertEquals(predicted, chunk(state, g, 5, -7));
    }

    @Test void aGeneratorThatSeedsItselfIsLeftAlone() {
        Seeding g = new Seeding(), plain = new Seeding();
        TerrainRandom state = new TerrainRandom();
        for (int x = 0; x < 4; x++) assertEquals(plain.terrain(x, 9), chunk(state, g, x, 9));
        assertEquals(plain.random.nextLong(), g.random.nextLong());
        assertEquals(5, g.calls, "one more run on the first chunk only");
    }

    @Test void aRandomOfItsOwnMakingIsLeftAlone() {
        Rooms g = new Rooms(), plain = new Rooms();
        g.random = new Random(WORLD) { };
        TerrainRandom state = new TerrainRandom();
        for (int x = 0; x < 3; x++) assertEquals(plain.terrain(x, 0), chunk(state, g, x, 0));
        assertEquals(3, g.calls);
    }

    @Test void thePopulationStartsFromTheChunkButTheWorldsRandomStays() {
        Rooms g = new Rooms();
        Random own = g.random;
        TerrainRandom.population(g, 77L, null);
        assertSame(own, g.random);
        assertEquals(new Random(77L).nextLong(), own.nextLong());
        long next = new Random(5L).nextLong();
        own.setSeed(5L);
        TerrainRandom.population(g, 77L, own);
        assertEquals(next, own.nextLong());
    }
}
