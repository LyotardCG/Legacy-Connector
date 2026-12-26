package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** A game with too little memory says so (#659: 2444 MB, a full collection of 1.4 s every 19 s, and a server that fell behind with cheap ticks). */
class HeapWatchTest {
    private static HeapWatch.Reading at(int second, long full, long fullMs) {
        return new HeapWatch.Reading(second * 1000L, 2444, 2200, 2100, full, fullMs);
    }

    @Test
    void theReportersSessionIsCalledTooLittleMemoryOnceInAWhile() {
        var watch = new HeapWatch();
        int told = 0, first = -1;
        String line = null;
        for (int s = 0; s <= 600; s++) {
            String l = watch.add(at(s, s / 19, s / 19 * 1441L));
            if (l == null) continue;
            told++;
            if (first < 0) first = s;
            line = l;
        }
        assertEquals(1, told);
        assertTrue(first <= 120, "told after " + first + " s");
        assertTrue(line.startsWith("The game has too little memory: "), line);
        assertTrue(line.contains("2444 MB"), line);
    }

    @Test
    void anEnoughOfMemoryAndOneLongCollectionSayNothing() {
        var watch = new HeapWatch();
        for (int s = 0; s <= 600; s++) assertNull(watch.add(at(s, s / 100, s / 100 * 1000L)));
        var loading = new HeapWatch();
        for (int s = 0; s <= 600; s++) assertNull(loading.add(at(s, s < 30 ? 0 : 1, s < 30 ? 0 : 9000)));
    }

    /** A quiet hour before does not hide it. */
    @Test
    void theLastTwoMinutesCount() {
        var watch = new HeapWatch();
        for (int s = 0; s <= 3600; s++) assertNull(watch.add(at(s, 0, 0)));
        String line = null;
        for (int s = 3601; s <= 3800 && line == null; s++) line = watch.add(at(s, (s - 3600) / 19, (s - 3600) / 19 * 1441L));
        assertNotNull(line);
    }

    @Test
    void theReportNamesMaximumShareAndCollectionsSinceTheLastOne() {
        var watch = new HeapWatch();
        watch.add(at(0, 2, 3000));
        String one = watch.text(at(100, 7, 10000), true);
        assertTrue(one.startsWith("Memory: at most 2444 MB for the game, 2200 MB in use (90%), 2100 MB of it left by the last collection of old data; "
                + "full collections since the last report 5, 7000 ms (1400 ms each"), one);
        assertTrue(one.contains("The game has too little memory"), one);
        String two = watch.text(at(400, 8, 11000), true);
        assertTrue(two.contains("since the last report 1, 1000 ms"), two);
        assertFalse(two.contains("too little"), two);
        assertTrue(watch.text(at(500, 8, 11000), false).contains("full collections so far 8, 11000 ms"));
    }

    @Test
    void aRealGameCanBeRead() {
        assertTrue(HeapWatch.forFile().startsWith("Memory: at most "));
    }
}
