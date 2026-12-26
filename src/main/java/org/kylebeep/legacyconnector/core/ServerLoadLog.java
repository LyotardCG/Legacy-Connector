package org.kylebeep.legacyconnector.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.common.MinecraftForge;
import org.kylebeep.legacyconnector.forge.compat.event.TickEvents.ServerTickEvent;
import org.kylebeep.legacyconnector.core.flags.Flags;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Whether a server gets slower with time (measurement aid, off unless {@code -Dlegacyconnector.serverLoadLog=<ticks>} or {@link #begin}): every so many
 * ticks one line with what a tick cost and what the levels hold ({@link ServerLoad}). A machine's speed says nothing here, so {@link #verdict}
 * compares periods of the same run. {@link TickProfile} gives finer times and counts nothing.
 */
public final class ServerLoadLog {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Perf");
    private static final List<Period> PERIODS = new ArrayList<>();
    private static boolean listening;
    private static long[] times = new long[0];
    private static int n;
    private static long start;

    private ServerLoadLog() {}

    /** One period: the mean and the median of its ticks in milliseconds. */
    record Period(double mean, double median, ServerLoad.Counts counts) {}

    public static void register(IEventBus game) {
        int ticks = Flags.SERVER_LOAD_LOG.getInt(0);
        if (ticks > 0) begin(ticks);
    }

    /** Starts over with periods of {@code ticks} ticks; a tick without a player is not counted. */
    public static synchronized void begin(int ticks) {
        PERIODS.clear();
        times = new long[ticks];
        n = 0;
        start = 0;
        if (listening) return;
        listening = true;
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((ServerTickEvent.Pre e) -> start = System.nanoTime());
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> tick(e.getServer()));
    }

    private static synchronized void tick(MinecraftServer server) {
        if (start == 0 || server.getPlayerCount() == 0) return;
        times[n++] = System.nanoTime() - start;
        if (n < times.length) return;
        n = 0;
        add(times, ServerLoad.Counts.of(server));
        LOG.info(line(PERIODS.size()));
    }

    static synchronized void add(long[] nanos, ServerLoad.Counts counts) {
        long[] s = nanos.clone();
        Arrays.sort(s);
        PERIODS.add(new Period(Arrays.stream(s).average().orElse(0) / 1e6, s[s.length / 2] / 1e6, counts));
    }

    /** Period {@code i} (from 1) in one line, or how far the measurement is. */
    public static synchronized String line(int i) {
        if (i > PERIODS.size()) return "waiting for period " + i + ": " + PERIODS.size() + " done, tick " + n + " of " + times.length;
        Period p = PERIODS.get(i - 1);
        return String.format(Locale.ROOT, "period %d: %.1f ms per tick, median %.1f;", i, p.mean, p.median)
                + p.counts.text(PERIODS.get(0).counts).replaceAll("\\s*\\n\\s*", " ").replace("(at the start of the session)", "(in period 1)");
    }

    /** The numbers of period {@code i}, short enough for one answer of a client scenario. */
    public static synchronized String numbers(int i) {
        if (i > PERIODS.size()) return line(i);
        Period p = PERIODS.get(i - 1);
        int blockEntities = 0, chunks = 0;
        for (ServerLoad.Level l : p.counts.levels().values()) {
            blockEntities += l.blockEntities();
            chunks += l.chunks();
        }
        return String.format(Locale.ROOT, "period %d: %.1f ms per tick, median %.1f; entities %d, block entities %d, chunks %d, handlers %d, heap %d MB, gc %d ms",
                i, p.mean, p.median, entities(p.counts), blockEntities, chunks, p.counts.handlers(), p.counts.heapMb(), p.counts.gcMs());
    }

    /** The entity types there were most of at the end of period {@code i}, all levels together; {@code still}: that many in chunks that do not tick entities. */
    public static synchronized String types(int i) {
        if (i > PERIODS.size()) return line(i);
        Map<String, Integer> all = new HashMap<>(), still = new HashMap<>();
        for (ServerLoad.Level l : PERIODS.get(i - 1).counts.levels().values()) {
            l.types().forEach((k, v) -> all.merge(k, v, Integer::sum));
            l.still().forEach((k, v) -> still.merge(k, v, Integer::sum));
        }
        StringBuilder out = new StringBuilder("types " + i + ":");
        for (var e : ServerLoad.most(all, 8)) {
            out.append(' ').append(e.getKey().replace("minecraft:", "")).append(' ').append(e.getValue());
            if (still.containsKey(e.getKey())) out.append(" (").append(still.get(e.getKey())).append(" still)");
            out.append(',');
        }
        return out.toString();
    }

    /**
     * {@code steady} or {@code grew}: the mean time of a tick in periods {@code from} to {@code to} against that in {@code firstFrom} to {@code firstTo};
     * {@code limit} times as much is growth.
     */
    public static synchronized String verdict(int firstFrom, int firstTo, int from, int to, double limit) {
        if (to > PERIODS.size()) return line(to);
        double was = mean(firstFrom, firstTo), now = mean(from, to);
        ServerLoad.Counts a = PERIODS.get(firstTo - 1).counts, b = PERIODS.get(to - 1).counts;
        return String.format(Locale.ROOT, "%s: %.1f ms per tick in periods %d to %d, %.1f in %d to %d, x%.2f; entities %d then, %d now", now >= was * limit ? "grew" : "steady",
                was, firstFrom, firstTo, now, from, to, now / was, entities(a), entities(b));
    }

    private static double mean(int from, int to) {
        return PERIODS.subList(from - 1, to).stream().mapToDouble(Period::mean).average().orElse(0);
    }

    private static int entities(ServerLoad.Counts c) {
        return c.levels().values().stream().mapToInt(ServerLoad.Level::entities).sum();
    }
}
