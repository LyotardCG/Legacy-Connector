package org.kylebeep.legacyconnector.core;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryType;
import java.util.ArrayDeque;
import java.util.Locale;
import java.util.Set;

/**
 * Whether the game has enough memory. With too little of it Java stops the whole game for a second or more to clear the heap (a full collection)
 * and soon has to again: the server falls behind and the picture stands still although no tick and no frame costs much. The reports say so
 * ({@link ServerLagLog}, {@code logs/legacyconnector-degraded.txt}), because nothing in their list of busy methods would.
 */
public final class HeapWatch {
    /** Collectors that stop the game and clear the whole heap. The others run beside it or take milliseconds. */
    private static final Set<String> FULL = Set.of("G1 Old Generation", "PS MarkSweep", "MarkSweepCompact");
    /** Percent of the time spent in full collections from which the memory is called too little. */
    static final int TOO_MUCH = 5;
    /** The share is looked at over this long, so that a quiet hour before does not hide it. */
    private static final long WINDOW_MS = 120_000;
    /** One long collection while a world loads is no lack of memory. */
    private static final int MIN_FULL = 3;
    /** The log has the line again after this long. */
    private static final long AGAIN_MS = 15 * 60_000;

    private static final HeapWatch GAME = new HeapWatch();

    /** The heap and the full collections since the game started; {@code liveMb}: what the last collection left in the old generation, -1 before the first. */
    record Reading(long atMs, long maxMb, long usedMb, long liveMb, long full, long fullMs) {}

    private final ArrayDeque<Reading> window = new ArrayDeque<>();
    private Reading told;
    private long worstPercent;
    private long warnedAt = Long.MIN_VALUE;

    HeapWatch() {}

    static Reading read() {
        Runtime rt = Runtime.getRuntime();
        long full = 0, fullMs = 0, live = -1;
        for (GarbageCollectorMXBean b : ManagementFactory.getGarbageCollectorMXBeans()) {
            if (!FULL.contains(b.getName())) continue;
            full += Math.max(0, b.getCollectionCount());
            fullMs += Math.max(0, b.getCollectionTime());
        }
        for (var pool : ManagementFactory.getMemoryPoolMXBeans()) {
            if (pool.getType() != MemoryType.HEAP || !(pool.getName().contains("Old") || pool.getName().contains("Tenured"))) continue;
            var after = pool.getCollectionUsage();
            if (after != null && after.getUsed() > 0) live = after.getUsed() >> 20;
        }
        return new Reading(System.nanoTime() / 1_000_000, rt.maxMemory() >> 20, (rt.totalMemory() - rt.freeMemory()) >> 20, live, full, fullMs);
    }

    /** Looks at the game's memory (every second or so). The line for the log when it became too little, else null. */
    public static String look() {
        return GAME.add(read());
    }

    /** The game's memory for a report: maximum, share in use, full collections since the last report. */
    public static String forReport() {
        return GAME.text(read(), true);
    }

    /** The same for a file that is written again and again: over the whole game. */
    public static String forFile() {
        return GAME.text(read(), false);
    }

    synchronized String add(Reading now) {
        if (told == null) told = now;
        window.addLast(now);
        // the first one is the newest that is old enough
        while (window.size() > 2 && now.atMs - second().atMs >= WINDOW_MS) window.removeFirst();
        long percent = recentPercent(now);
        worstPercent = Math.max(worstPercent, percent);
        if (percent <= TOO_MUCH || warnedAt != Long.MIN_VALUE && now.atMs - warnedAt < AGAIN_MS) return null;
        warnedAt = now.atMs;
        return tooLittle(percent, now);
    }

    private Reading second() {
        var it = window.iterator();
        it.next();
        return it.next();
    }

    private long recentPercent(Reading now) {
        if (window.isEmpty()) return 0;
        Reading from = window.getFirst();
        return now.full - from.full < MIN_FULL ? 0 : percent(from, now, WINDOW_MS / 2);
    }

    private static long percent(Reading from, Reading to, long atLeastMs) {
        return (to.fullMs - from.fullMs) * 100 / Math.max(Math.max(1, atLeastMs), to.atMs - from.atMs);
    }

    synchronized String text(Reading now, boolean sinceLast) {
        Reading from = sinceLast && told != null ? told : null;
        long full = now.full - (from == null ? 0 : from.full), ms = now.fullMs - (from == null ? 0 : from.fullMs);
        StringBuilder out = new StringBuilder(String.format(Locale.ROOT, "Memory: at most %d MB for the game, %d MB in use (%d%%)", now.maxMb, now.usedMb,
                now.usedMb * 100 / Math.max(1, now.maxMb)));
        if (now.liveMb >= 0) out.append(", ").append(now.liveMb).append(" MB of it left by the last collection of old data");
        out.append("; full collections ").append(from == null ? "so far " : "since the last report ").append(full).append(", ").append(ms).append(" ms");
        if (full > 0) out.append(" (").append(ms / full).append(" ms each, the whole game stands still)");
        out.append('.');
        long percent = recentPercent(now);
        if (sinceLast) {
            if (from != null && full >= MIN_FULL) percent = Math.max(percent, percent(from, now, WINDOW_MS / 2));
            told = now;
        } else percent = Math.max(percent, worstPercent);
        if (percent > TOO_MUCH) out.append(' ').append(tooLittle(percent, now));
        return out.toString();
    }

    private static String tooLittle(long percent, Reading now) {
        return "The game has too little memory: it stood still for " + percent + "% of the time to clear its " + now.maxMb
                + " MB. Give it more in the launcher (-Xmx), as long as the computer has that much free.";
    }
}
