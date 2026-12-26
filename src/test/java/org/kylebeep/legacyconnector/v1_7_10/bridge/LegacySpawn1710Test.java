package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/** 1.7.10's spawn search for an overworld of a legacy world type: the biome provider's pick, then the walk on the same random. */
class LegacySpawn1710Test {
    private static final long SEED = 1234567L;

    @Test
    void takesTheBiomeProvidersColumnWhenItIsSpawnable() {
        int[] xz = LegacySpawn1710.Search.choose(SEED, (x, z, range, random) -> {
            assertEquals(0, x);
            assertEquals(0, z);
            assertEquals(256, range);
            return new int[] {120, -36};
        }, (x, z) -> true, new Terrain(-1));
        assertArrayEquals(new int[] {120, -36}, xz);
    }

    @Test
    void walksOnTheRandomTheBiomePickUsedUntilTheColumnIsAccepted() {
        // the reference: the provider draws two numbers, then 1.7.10's walk goes on with the same random
        Random reference = new Random(SEED);
        reference.nextInt(10);
        reference.nextInt(10);
        int x = 40;
        int z = 8;
        for (int i = 0; i < 3; i++) {
            x += reference.nextInt(64) - reference.nextInt(64);
            z += reference.nextInt(64) - reference.nextInt(64);
        }
        AtomicInteger asked = new AtomicInteger();
        int[] xz = LegacySpawn1710.Search.choose(SEED, (bx, bz, range, random) -> {
            random.nextInt(10);
            random.nextInt(10);
            return new int[] {40, 8};
        }, (cx, cz) -> asked.incrementAndGet() == 4, new Terrain(-1));
        assertArrayEquals(new int[] {x, z}, xz);
        assertEquals(4, asked.get());
    }

    @Test
    void stopsAfterItsChunksAndTakesTheFirstDryColumn() {
        Terrain terrain = new Terrain(3);
        int[] xz = LegacySpawn1710.Search.choose(SEED, (bx, bz, range, random) -> null, (cx, cz) -> false, terrain);
        assertEquals(LegacySpawn1710.Search.MAX_CHUNKS, terrain.loaded.size());
        assertArrayEquals(terrain.third, xz);
    }

    @Test
    void staysWhereItBeganWithoutDryLand() {
        Terrain terrain = new Terrain(-1);
        int[] xz = LegacySpawn1710.Search.choose(SEED, (bx, bz, range, random) -> new int[] {120, -36}, (cx, cz) -> false, terrain);
        assertEquals(LegacySpawn1710.Search.MAX_CHUNKS, terrain.loaded.size());
        assertArrayEquals(new int[] {120, -36}, xz);
    }

    @Test
    void theColumnsChunkIsLoadedBeforeTheProviderIsAsked() {
        Terrain terrain = new Terrain(-1);
        AtomicInteger asked = new AtomicInteger();
        LegacySpawn1710.Search.choose(SEED, (bx, bz, range, random) -> new int[] {-1, 17}, (x, z) -> {
            assertTrue(terrain.loaded.contains((x >> 4) + "," + (z >> 4)), x + " " + z);
            return asked.incrementAndGet() == 10;
        }, terrain);
        assertEquals(10, asked.get());
    }

    /** Terrain whose n-th asked column is dry; no chunk is loaded twice. */
    private static final class Terrain implements LegacySpawn1710.Search.Terrain {
        final java.util.Set<String> loaded = new java.util.HashSet<>();
        final int dryAt;
        int asked;
        int[] third;

        Terrain(int dryAt) {
            this.dryAt = dryAt;
        }

        @Override
        public void load(int chunkX, int chunkZ) {
            assertTrue(loaded.add(chunkX + "," + chunkZ));
        }

        @Override
        public boolean dry(int x, int z) {
            if (++asked != dryAt) return false;
            third = new int[] {x, z};
            return true;
        }
    }
}
