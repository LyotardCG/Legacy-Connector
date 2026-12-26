package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class PackedChunkWritesTest {
    private static List<String> all(PackedChunkWrites w) {
        List<String> out = new ArrayList<>();
        w.forEach((x, y, z, value, source) -> out.add(x + "," + y + "," + z + "=" + value + "/" + source));
        return out;
    }

    @Test
    void aLaterWriteReplacesTheEarlierOneAndTakesItsOwnTurn() {
        var w = new PackedChunkWrites();
        assertTrue(w.put(1, 70, 2, 5, 3, false));
        assertTrue(w.put(15, -2048, 15, 6, 3, false));
        assertFalse(w.put(1, 70, 2, 7, 4095, false));
        assertEquals(List.of("15,-2048,15=6/3", "1,70,2=7/4095"), all(w));
        assertEquals(2, w.size());
        assertEquals(4095, w.sourceOf(1, 70, 2));
    }

    @Test
    void aWriteInPlaceKeepsItsTurn() {
        var w = new PackedChunkWrites();
        w.put(1, 70, 2, 5, 0, false);
        w.put(1, 2047, 2, -16, 0, false);
        w.put(1, 70, 2, 7, 0, true);
        assertEquals(List.of("1,70,2=7/0", "1,2047,2=-16/0"), all(w));
        assertEquals(-16, w.get(1, 2047, 2));
        assertEquals(PackedChunkWrites.NONE, w.get(2, 70, 2));
    }

    @Test
    void agreesWithAMapOverManyRewrites() {
        var random = new Random(7);
        var w = new PackedChunkWrites();
        var model = new LinkedHashMap<String, Integer>();
        for (int i = 0; i < 60_000; i++) {
            int x = random.nextInt(16), y = random.nextInt(24) - 12, z = random.nextInt(16), value = random.nextInt(30_000) - 16;
            boolean inPlace = random.nextInt(3) == 0;
            String key = x + "," + y + "," + z;
            assertEquals(!model.containsKey(key), w.put(x, y, z, value, 1, inPlace));
            if (!inPlace) model.remove(key);
            model.put(key, value);
        }
        List<String> expected = new ArrayList<>();
        model.forEach((k, v) -> expected.add(k + "=" + v + "/1"));
        assertEquals(expected, all(w));
        assertEquals(model.size(), w.size());
    }

    /** DeferredGenWrites turns its share of memory per generator into a number of blocks with this figure. */
    @Test
    void aWriteTakesAtMost28BytesInAWellFilledChunk() {
        var w = new PackedChunkWrites();
        for (int y = 0; y < 100; y++) {
            for (int c = 0; c < 256; c++) {
                w.put(c & 15, y, c >> 4, 1, 1, false);
                w.put(c & 15, y, c >> 4, 0, 1, false);
                if (y > 0) w.put(c & 15, y - 1, c >> 4, 2, 1, false); // built over what stood there
                if (w.size() > 500) assertTrue(w.bytes() <= 28 * w.size(), w.bytes() + " bytes for " + w.size());
            }
        }
    }

    @Test
    void aRemovedWriteIsGoneAndItsPlaceCanBeUsedAgain() {
        var random = new Random(11);
        var w = new PackedChunkWrites();
        var expected = new java.util.HashMap<Integer, Integer>();
        for (int i = 0; i < 60_000; i++) {
            int x = random.nextInt(16), z = random.nextInt(16), y = random.nextInt(40), at = y << 8 | z << 4 | x;
            if (random.nextInt(3) == 0) {
                assertEquals(expected.remove(at) != null, w.remove(x, y, z));
                assertEquals(PackedChunkWrites.NONE, w.get(x, y, z));
                assertEquals(-1, w.sourceOf(x, y, z));
            } else {
                assertEquals(expected.put(at, i) == null, w.put(x, y, z, i, 2, random.nextBoolean()));
            }
            assertEquals(expected.size(), w.size());
        }
        var seen = new java.util.HashMap<Integer, Integer>();
        w.forEach((x, y, z, value, source) -> seen.put(y << 8 | z << 4 | x, value));
        assertEquals(expected, seen);
    }
}
