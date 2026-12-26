package org.kylebeep.legacyconnector.core.worldgen;

import java.util.Random;
import java.util.function.Supplier;

/**
 * The random numbers of one legacy generator's terrain and population, for the generators that never seed them for the chunk.
 *
 * <p>Most generators seed their {@code Random} with the chunk's coordinates first, in {@code provideChunk}/{@code generateChunk}/{@code getChunk} and in {@code populate}. Some
 * draw from it as the call before left it (DivineRPG's Arcana chooses its rooms so): in the old game the terrain of a chunk then depended on every chunk made
 * before it, one after the other. Here worker threads ask for chunks in another order each time, and a chunk predicted for a far read had nothing in common
 * with the one made later. Such a generator gets a random seeded from the world and the chunk: as good as any other place in the old row of numbers, and the
 * same each time. A generator that seeds itself is left alone.
 *
 * <p>Which of the two it is shows on its first chunk. That chunk is made as the mod wrote it first (a generator may set up its noise then, from numbers that
 * follow from the world's seed), and once more with a random that notices being asked before it was seeded. One object per generator instance; every call
 * under that generator's lock.
 */
public final class TerrainRandom {
    private enum State { UNKNOWN, SEEDS_ITSELF, SEEDED_HERE }

    private State state = State.UNKNOWN;

    /** The random for a chunk of a world, spread so that neighbours have nothing in common. */
    public static long seed(long worldSeed, int chunkX, int chunkZ) {
        Random random = new Random(worldSeed);
        long a = random.nextLong() | 1L, b = random.nextLong() | 1L;
        return chunkX * a + chunkZ * b ^ worldSeed;
    }

    /** The generator's own terrain call for the chunk {@code seed} belongs to; never inside another call of the same generator. */
    public <T> T terrain(Object generator, long seed, Supplier<T> terrain) {
        if (state == State.SEEDED_HERE) return OwnRandoms.run(generator, seed, terrain);
        T asWritten = terrain.get();
        if (state == State.SEEDS_ITSELF || asWritten == null) return asWritten;
        if (!OwnRandoms.plain(generator)) {
            state = State.SEEDS_ITSELF; // no random of its own in a field, or one of its own making: nothing here can stand in for it
            return asWritten;
        }
        boolean[] unseeded = new boolean[1];
        T again;
        try {
            again = OwnRandoms.run(generator, () -> new Watched(seed, unseeded), terrain);
        } catch (RuntimeException | LinkageError e) {
            state = State.SEEDS_ITSELF; // it cannot make a chunk twice: leave it be
            return asWritten;
        }
        state = unseeded[0] && again != null ? State.SEEDED_HERE : State.SEEDS_ITSELF;
        return state == State.SEEDED_HERE ? again : asWritten;
    }

    /** Before the generator's populate: its randoms start from the chunk's seed. A populate that seeds them itself, as most do, is not changed by it. */
    public static void population(Object generator, long seed, Random shared) {
        OwnRandoms.seed(generator, seed, shared);
    }

    /** Notices a number drawn before the generator seeded it. */
    private static final class Watched extends Random {
        private static final long serialVersionUID = 1L;
        private final transient boolean[] unseeded;
        private boolean seeded;

        Watched(long seed, boolean[] unseeded) {
            super(seed);
            this.unseeded = unseeded;
            seeded = false; // (Random's constructor calls setSeed)
        }

        @Override
        public synchronized void setSeed(long seed) {
            super.setSeed(seed);
            seeded = true;
        }

        @Override
        protected int next(int bits) {
            if (!seeded) unseeded[0] = true;
            return super.next(bits);
        }
    }
}
