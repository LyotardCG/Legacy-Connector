package org.kylebeep.legacyconnector.core.problems;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class StuckThreadsTest {
    private static StackTraceElement[] stack(String... classes) {
        StackTraceElement[] out = new StackTraceElement[classes.length];
        for (int i = 0; i < classes.length; i++) out[i] = new StackTraceElement(classes[i], "run", "X.java", 1);
        return out;
    }

    @Test
    void namesTheMainThreadAndThoseInsideTheGamesOrAModsCode() {
        Map<Thread, StackTraceElement[]> all = new LinkedHashMap<>();
        Thread main = new Thread("Server thread"), idle = new Thread("Worker-Main-1"), mod = new Thread("Worker-Main-2"), own = new Thread("LegacyConnector-x");
        all.put(idle, stack("jdk.internal.misc.Unsafe", "java.util.concurrent.ForkJoinPool"));
        all.put(mod, stack("java.lang.Object", "some.mod.Loader"));
        all.put(own, stack("org.kylebeep.legacyconnector.core.X"));
        all.put(main, stack("jdk.internal.misc.Unsafe"));
        String text = StuckThreads.describe(all, main);
        assertTrue(text.startsWith("\n  Server thread ["), text);
        assertTrue(text.contains("some.mod.Loader"), text);
        assertFalse(text.contains("Worker-Main-1") || text.contains("LegacyConnector-x"), text);
    }
}
