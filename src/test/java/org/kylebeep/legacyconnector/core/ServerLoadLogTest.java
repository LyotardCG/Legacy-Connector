package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

/** The periods of one run are compared with each other, never with a fixed time. */
class ServerLoadLogTest {
    private static void period(int ms, int mobs) {
        long[] t = new long[21];
        java.util.Arrays.fill(t, ms * 1_000_000L);
        ServerLoadLog.add(t, new ServerLoad.Counts(Map.of("minecraft:overworld", new ServerLoad.Level(mobs, 3, 600, Map.of("a:mob", mobs), mobs == 90 ? Map.of("a:mob", 30) : Map.of())), 100, 2000, 50));
    }

    @Test
    void growthIsAgainstTheEarlierPeriods() {
        for (int[] p : new int[][] {{90, 1}, {40, 10}, {40, 12}, {80, 90}, {88, 95}}) period(p[0], p[1]);
        String grew = ServerLoadLog.verdict(2, 3, 4, 5, 1.5);
        assertTrue(grew.startsWith("grew: 40.0 ms per tick in periods 2 to 3, 84.0 in 4 to 5, x2.10; entities 12 then, 95 now"), grew);
        assertTrue(ServerLoadLog.verdict(2, 2, 3, 3, 1.5).startsWith("steady: "));
        assertTrue(ServerLoadLog.verdict(2, 3, 5, 6, 1.5).startsWith("waiting for period 6: 5 done"));
        String two = ServerLoadLog.numbers(2);
        assertTrue(two.startsWith("period 2: 40.0 ms per tick, median 40.0; entities 10, block entities 3, chunks 600, handlers 100, heap 2000 MB"), two);
        assertTrue(ServerLoadLog.types(4).equals("types 4: a:mob 90 (30 still),"), ServerLoadLog.types(4));
        assertTrue(ServerLoadLog.line(4).contains("90 (1) entities (30 in chunks that do not tick them)") && !ServerLoadLog.line(4).contains("\n"), ServerLoadLog.line(4));
    }
}
