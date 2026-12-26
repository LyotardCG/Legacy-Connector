package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import java.util.TreeMap;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** The tries per pack of SpawnerAnimals (1.7.10, 1.8.9) and WorldEntitySpawner (1.9 to 1.12.2). */
class SpawnPacksTest {
    private final java.util.function.Function<net.minecraft.world.entity.EntityType<?>, String> before = SpawnPacks.version;

    @AfterEach
    void restore() {
        SpawnPacks.version = before;
    }

    private static Map<Integer, Integer> drawn(String version, int given) {
        SpawnPacks.version = t -> version;
        RandomSource random = RandomSource.create(5);
        Map<Integer, Integer> out = new TreeMap<>();
        for (int i = 0; i < 4000; i++) out.merge(SpawnPacks.tries(null, random, given), 1, Integer::sum);
        return out;
    }

    @Test
    void aModernMobKeepsWhatItsEntrySays() {
        assertEquals(Map.of(2, 4000), drawn(null, 2));
    }

    @Test
    void fourTriesUpTo189() {
        assertEquals(Map.of(4, 4000), drawn("1.7.10", 1));
        assertEquals(Map.of(4, 4000), drawn("1.8.9", 1));
    }

    @Test
    void oneToFourAlikeFrom19To1122() {
        for (String v : new String[] {"1.9.4", "1.10.2", "1.11.2", "1.12.2"}) {
            Map<Integer, Integer> d = drawn(v, 1);
            assertEquals(java.util.Set.of(1, 2, 3, 4), d.keySet(), v);
            for (int n : d.values()) assertEquals(1000, n, 150, v);
        }
    }
}
