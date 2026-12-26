package org.kylebeep.legacyconnector.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.server.ServerStartedEvent;
import org.kylebeep.legacyconnector.forge.compat.event.TickEvents.ServerTickEvent;
import org.kylebeep.legacyconnector.core.flags.Flags;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Test rig only (runs with the in-game self tests): says what a server that seems to hang is doing. A daemon thread looks at the server
 * thread's stack four times a second. When a tick passes {@link #LONG_TICK_SECONDS} its stack is logged while it runs, and when it ends the code
 * the time went to; when the ticks of a window come slower than {@link #SLOW_TICKS_PER_SECOND} a second, the same for the window. The tests that run inside
 * the server's start event are not ticks and are not looked at. A few reports per run at most.
 */
public final class SelfTestStalls {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/SelfTest");
    static final int LONG_TICK_SECONDS = 10;
    static final int SLOW_TICKS_PER_SECOND = 5;
    private static final int WINDOW_SECONDS = 10;
    private static final int SAMPLE_MILLIS = 250;
    private static final int MAX_REPORTS = 3;

    private static volatile long tickStart; // nanoTime, 0 between ticks
    private static volatile long ticks;

    private SelfTestStalls() {}

    public static void register() {
        if (!Flags.ENTITY_SELF_TEST.on()) return;
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (ServerTickEvent.Pre e) -> tickStart = System.nanoTime() | 1);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, (ServerTickEvent.Post e) -> {
            ticks++;
            tickStart = 0;
        });
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (ServerStartedEvent e) -> {
            Thread t = new Thread(() -> watch(e.getServer()), "legacyconnector-selftest-stalls");
            t.setDaemon(true);
            t.start();
        });
    }

    private static void watch(MinecraftServer server) {
        Thread thread = server.getRunningThread();
        Samples tick = new Samples(), window = new Samples();
        long sampled = 0, windowStart = 0, windowTicks = 0;
        boolean stackLogged = false;
        int longTicks = 0, slowWindows = 0;
        while (server.isRunning() && (longTicks < MAX_REPORTS || slowWindows < MAX_REPORTS)) {
            try {
                Thread.sleep(SAMPLE_MILLIS);
            } catch (InterruptedException ex) {
                return;
            }
            long now = System.nanoTime(), start = tickStart;
            if (sampled != 0 && start != sampled) { // the tick looked at has ended
                if (stackLogged) {
                    longTicks++;
                    LOG.warn("SELF TEST STALL: the server tick took {} s; its time went to {}", (now - sampled) / 1_000_000_000L, tick.summary(8));
                }
                tick = new Samples();
                stackLogged = false;
            }
            sampled = start;
            if (windowStart == 0) {
                if (start == 0 && ticks == 0) continue; // the start event's tests
                windowStart = now;
                windowTicks = ticks;
            }
            StackTraceElement[] stack = start == 0 ? null : thread.getStackTrace();
            if (stack != null) {
                tick.add(stack);
                window.add(stack);
                if (!stackLogged && longTicks < MAX_REPORTS && now - start > LONG_TICK_SECONDS * 1_000_000_000L) {
                    stackLogged = true;
                    StringBuilder sb = new StringBuilder();
                    for (StackTraceElement f : stack) sb.append("\n\tat ").append(f);
                    LOG.warn("SELF TEST STALL: a server tick runs for more than {} s; the server thread now:{}", LONG_TICK_SECONDS, sb);
                }
            }
            if (now - windowStart >= WINDOW_SECONDS * 1_000_000_000L) {
                long done = ticks - windowTicks;
                // a window inside one long tick is that tick's report
                if (done > 0 && slowWindows < MAX_REPORTS && slow(done, now - windowStart)) {
                    slowWindows++;
                    LOG.warn("SELF TEST STALL: {} server ticks in {} s; the time went to {}", done, (now - windowStart) / 1_000_000_000L, window.summary(8));
                }
                window = new Samples();
                windowStart = now;
                windowTicks = ticks;
            }
        }
    }

    static boolean slow(long ticks, long nanos) {
        return ticks * 1_000_000_000L < SLOW_TICKS_PER_SECOND * nanos;
    }

    /** Stacks of the server thread, counted by the mod code nearest to their top (else by the game's). */
    static final class Samples {
        private final Map<String, Integer> counts = new HashMap<>();
        private int total;

        void add(StackTraceElement[] stack) {
            if (stack.length == 0) return;
            total++;
            counts.merge(ticker(stack), 1, Integer::sum);
        }

        String summary(int most) {
            List<Map.Entry<String, Integer>> all = new ArrayList<>(counts.entrySet());
            all.sort(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()));
            StringBuilder sb = new StringBuilder();
            for (var e : all.subList(0, Math.min(most, all.size()))) {
                sb.append(sb.isEmpty() ? "" : ", ").append(e.getKey()).append(' ').append(Math.round(100.0 * e.getValue() / total)).append('%');
            }
            return sb.append(" (").append(total).append(" samples)").toString();
        }
    }

    /** The frame of a stack to blame: the topmost one of a mod, else the topmost one that is not Java's own. */
    static String ticker(StackTraceElement[] stack) {
        StackTraceElement game = null;
        for (StackTraceElement f : stack) {
            String module = f.getModuleName(), name = f.getClassName();
            if (module != null && (module.startsWith("java.") || module.startsWith("jdk.")) || name.startsWith("java.") || name.startsWith("jdk.")) continue;
            if (game == null) game = f;
            // libraries and the game itself: what they were doing is said by the mod's frame below them
            if (module == null || module.equals("minecraft") || module.equals("neoforge") || module.equals("legacyconnector")
                    || name.startsWith("net.minecraft.") || name.startsWith("com.mojang.") || name.startsWith("legacyconnector.")
                    || name.startsWith("org.kylebeep.legacyconnector.") || name.startsWith("it.unimi.") || name.startsWith("com.google.")) continue;
            return module + "/" + name + "." + f.getMethodName();
        }
        return game == null ? "java" : game.getClassName() + "." + game.getMethodName();
    }
}
