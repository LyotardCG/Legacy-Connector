package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** What the log says of a server that falls behind (#659: five seconds of a mod's ability were over in a moment). */
class ServerLagLogTest {
    private static final long MS = 1_000_000L, TICK = 50 * MS;

    @Test
    void ticksAtTheirPaceSayNothing() {
        var pace = new ServerLagLog.Pace();
        for (int i = 0; i < 400; i++) assertNull(pace.tick(i * TICK, 0, TICK));
        // a slow server is not a rush either
        for (int i = 0; i < 400; i++) assertNull(pace.tick(400 * TICK + i * 90 * MS, i * 40 * MS, TICK));
    }

    @Test
    void aHundredTicksWithoutAPauseAreToldOnce() {
        var pace = new ServerLagLog.Pace();
        long now = 0;
        for (int i = 0; i < 150; i++) assertNull(pace.tick(now += 90 * MS, 6000 * MS, TICK));
        String line = null;
        int told = 0;
        for (int i = 0; i < 200; i++) {
            String s = pace.tick(now += 2 * MS, 6000 * MS, TICK);
            if (s != null) {
                line = s;
                told++;
            }
        }
        assertEquals(1, told);
        assertNotNull(line);
        assertTrue(line.contains("100 ticks, 5.0 s of game time"), line);
        assertTrue(line.contains("it was 6.0 s behind"), line);
    }

    @Test
    void aResetForgetsTheTicksBefore() {
        var pace = new ServerLagLog.Pace();
        for (int i = 0; i < 99; i++) pace.tick(i, 0, TICK);
        pace.reset();
        for (int i = 0; i < 100; i++) assertNull(pace.tick(i, 0, TICK));
        assertNotNull(pace.tick(100, 0, TICK));
    }

    @Test
    void differentStacksShareTheirBusyMethod() {
        var tree = new ServerLagLog.Tree();
        for (int i = 0; i < 60; i++) tree.add(stack("leaf" + i, "slowMob", "tickEntities", "run"));
        for (int i = 0; i < 38; i++) tree.add(stack("wait", "tickChunks", "run"));
        tree.add(stack("rare", "run"));
        tree.add(new StackTraceElement[0]);
        String text = tree.text();
        assertEquals(99, tree.total());
        assertTrue(text.contains("60% a.B.slowMob"), text);
        assertTrue(text.contains("38% a.B.wait"), text);
        assertTrue(text.contains("100% a.B.run"), text);
        assertFalse(text.contains("tickEntities") || text.contains("leaf") || text.contains("rare"), text);
    }

    private static StackTraceElement[] stack(String... methods) {
        var out = new StackTraceElement[methods.length];
        for (int i = 0; i < methods.length; i++) out[i] = new StackTraceElement("a.B", methods[i], "B.java", 1);
        return out;
    }
}
