package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_7_10.bridge.LateSpawnEdits1710.Entry;

/** Which mobs of a biome's spawn list count as changed since the world's data was built. */
class LateSpawnEdits1710Test {
    private static final Entry ZOMBIE = new Entry(Integer.class, 100, 4, 4);
    private static final Entry SPIDER = new Entry(Long.class, 100, 4, 4);

    @Test
    void refilledWithCopiesInAnotherOrderIsNoChange() {
        assertTrue(LateSpawnEdits1710.diff(List.of(ZOMBIE, SPIDER), List.of(new Entry(Long.class, 100, 4, 4), new Entry(Integer.class, 100, 4, 4))).isEmpty());
    }

    @Test
    void removedAddedAndReweighed() {
        Entry heavier = new Entry(Long.class, 300, 1, 2);
        Entry added = new Entry(String.class, 5, 1, 1);
        Map<Class<?>, List<Entry>> diff = LateSpawnEdits1710.diff(List.of(ZOMBIE, SPIDER), List.of(heavier, added));
        assertEquals(Map.of(Integer.class, List.of(), Long.class, List.of(heavier), String.class, List.of(added)), diff);
    }
}
