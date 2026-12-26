package org.kylebeep.legacyconnector.core.problems;

import java.util.Arrays;
import java.util.Map;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.server.ServerStartedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Says where a start that no longer moves is held up: the stack of the main thread and of every other thread that is inside the game's or a mod's
 * code. The client's loading screen has its own clock ({@code ProblemsClient}); a dedicated server that hangs before "Done" printed nothing at all, so
 * its main thread is looked at until it has started, and reported when its stack has not changed for two minutes (a large pack that is only slow
 * changes it all the time). Nothing runs once the server has started.
 */
public final class StuckThreads {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Problems");
    static final int FRAMES = 60, OTHERS = 12, REPORTS = 2;
    private static final long LOOK_MS = 10_000, STUCK_MS = 120_000;
    private static volatile boolean started;

    private StuckThreads() {}

    /** Dedicated server, at mod construction. */
    public static void watchServerStart() {
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((ServerStartedEvent e) -> started = true);
        Thread t = new Thread(StuckThreads::watch, "LegacyConnector-start-watchdog");
        t.setDaemon(true);
        t.start();
    }

    private static void watch() {
        StackTraceElement[] last = null;
        long since = System.nanoTime();
        int reports = 0;
        while (!started && reports < REPORTS) {
            try {
                Thread.sleep(LOOK_MS);
                Map<Thread, StackTraceElement[]> all = Thread.getAllStackTraces();
                Thread main = mainThread(all);
                if (main == null) continue;
                StackTraceElement[] now = all.get(main);
                if (!Arrays.equals(now, last)) {
                    last = now;
                    since = System.nanoTime();
                    continue;
                }
                long ms = (System.nanoTime() - since) / 1_000_000;
                if (started || ms < STUCK_MS * (reports + 1)) continue;
                reports++;
                LOG.warn("the server has not started and its main thread has not moved for {} s; the threads below hold it up:{}", ms / 1000, describe(all, main));
            } catch (InterruptedException e) {
                return;
            } catch (Throwable ignored) {
                // a diagnostic must never break the game
            }
        }
    }

    /** The server's own thread once there is one, before that the one that starts the game. */
    private static Thread mainThread(Map<Thread, StackTraceElement[]> all) {
        Thread main = null;
        for (Thread t : all.keySet()) {
            if (t.getName().equals("Server thread")) return t;
            if (t.getName().equals("main")) main = t;
        }
        return main;
    }

    /** {@code main} first, then the threads that are inside code other than the JDK's (an idle pool worker is not); one header line per thread. */
    public static String describe(Map<Thread, StackTraceElement[]> all, Thread main) {
        StringBuilder out = new StringBuilder();
        if (main != null && all.containsKey(main)) append(out, main, all.get(main));
        int others = 0;
        for (Map.Entry<Thread, StackTraceElement[]> e : all.entrySet()) {
            Thread t = e.getKey();
            if (t == main || t == Thread.currentThread() || !busy(t.getName(), e.getValue())) continue;
            if (others++ >= OTHERS) break;
            append(out, t, e.getValue());
        }
        return out.toString();
    }

    static boolean busy(String name, StackTraceElement[] stack) {
        if (name.startsWith("LegacyConnector") || name.startsWith("Legacy Connector")) return false;  // the layer's own watching threads
        for (StackTraceElement f : stack) {
            String c = f.getClassName();
            if (!c.startsWith("java.") && !c.startsWith("jdk.") && !c.startsWith("sun.") && !c.startsWith("com.sun.") && !c.startsWith("io.netty.")) return true;
        }
        return false;
    }

    private static void append(StringBuilder out, Thread t, StackTraceElement[] stack) {
        out.append("\n  ").append(t.getName()).append(" [").append(t.getState()).append(']');
        for (int i = 0; i < Math.min(FRAMES, stack.length); i++) out.append("\n    at ").append(stack[i]);
    }
}
