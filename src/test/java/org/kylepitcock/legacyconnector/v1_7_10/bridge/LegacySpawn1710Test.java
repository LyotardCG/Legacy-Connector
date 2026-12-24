package org.kylepitcock.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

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
        }, (x, z) -> true);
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
        }, (cx, cz) -> asked.incrementAndGet() == 4);
        assertArrayEquals(new int[] {x, z}, xz);
        assertEquals(4, asked.get());
    }

    @Test
    void startsAtTheOriginWithoutASpawnBiomeAndGivesUpAfterAThousandSteps() {
        AtomicInteger asked = new AtomicInteger();
        Random reference = new Random(SEED);
        int x = 0;
        int z = 0;
        for (int i = 0; i < 1000; i++) {
            x += reference.nextInt(64) - reference.nextInt(64);
            z += reference.nextInt(64) - reference.nextInt(64);
        }
        int[] xz = LegacySpawn1710.Search.choose(SEED, (bx, bz, range, random) -> null, (cx, cz) -> {
            asked.incrementAndGet();
            return false;
        });
        assertArrayEquals(new int[] {x, z}, xz);
        assertEquals(1000, asked.get());
    }
}
