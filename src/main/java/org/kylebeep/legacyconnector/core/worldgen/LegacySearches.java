package org.kylebeep.legacyconnector.core.worldgen;

import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerLevel;
import org.kylebeep.legacyconnector.core.ReadyChunks;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Bounds what a mod generator's own structure search ({@code getNearestStructurePos}, {@code findClosestStructure}) may cost the server thread, where
 * {@code /locate} and eyes of ender run it. Its code cannot be stopped from outside, so it runs out of chunks instead: after {@link #MAX_CHUNKS} loaded
 * ones, or {@link #SLOW_MILLIS}, the chunks it still asks for read as not loaded, and it ends as over unknown land. The answer of a search that went
 * over either bound is kept for the next questions from about the same place. One log line for each generator and structure name.
 *
 * <p>Also the bounds of one explicit action of legacy code on the server thread ({@link #action}: a command, a player's packet or click, a teleporter
 * placing a traveller), inside which a read of a chunk nobody has loaded loads it, as every read did in the old game. What one player asks for in a row
 * shares a second bound ({@link PlayerLoads}).
 */
public final class LegacySearches {
    static final int MAX_CHUNKS = 64;
    static final long SLOW_MILLIS = 5_000;
    /** A remembered answer serves a question from no further than this away: the walk to the place where the next eye is thrown. */
    static final int NEAR = 256;

    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Structures");
    private static final ThreadLocal<Budget> RUNNING = new ThreadLocal<>();
    private static final ThreadLocal<Budget> ACTION = new ThreadLocal<>();
    private static final Map<Object, Map<String, Answer>> SLOW = new WeakHashMap<>();
    private static final Set<String> REPORTED = ConcurrentHashMap.newKeySet();

    private LegacySearches() {}

    private static final class Budget {
        final int maxChunks;
        final long maxMillis;
        /** The kind of action, null for a structure search. */
        final Action kind;
        /** The player whose packet or click it is, null when nobody's. */
        final PlayerLoads player;
        final long start = System.nanoTime();
        int loaded;
        boolean refused;

        Budget(int maxChunks, long maxMillis) {
            this(maxChunks, maxMillis, null, null);
        }

        Budget(int maxChunks, long maxMillis, Action kind, PlayerLoads player) {
            this.maxChunks = maxChunks;
            this.maxMillis = maxMillis;
            this.kind = kind;
            this.player = player;
        }

        boolean take() {
            if (loaded >= maxChunks || millis() > maxMillis) {
                refused = true;
                return false;
            }
            if (player != null && !player.take(kind)) return false; // reported there
            loaded++;
            return true;
        }

        long millis() {
            return (System.nanoTime() - start) / 1_000_000L;
        }
    }

    private record Answer(int x, int z, Object found) {}

    /** Runs a generator's search; {@code repeatable} is false for one that must not answer the same structure twice (maps to unexplored ones). */
    @SuppressWarnings("unchecked")
    public static <T> T run(Object generator, String name, int x, int z, boolean repeatable, Supplier<T> search) {
        if (RUNNING.get() != null) return search.get(); // a search inside a search shares its budget
        if (repeatable) {
            synchronized (SLOW) {
                Answer known = SLOW.getOrDefault(generator, Map.of()).get(name);
                if (known != null && Math.abs((long) known.x - x) <= NEAR && Math.abs((long) known.z - z) <= NEAR) return (T) known.found;
            }
        }
        Budget budget = new Budget(MAX_CHUNKS, SLOW_MILLIS);
        RUNNING.set(budget);
        T found;
        try {
            found = search.get();
        } finally {
            RUNNING.remove();
        }
        long millis = budget.millis();
        if (budget.refused || millis > SLOW_MILLIS) {
            if (repeatable) {
                synchronized (SLOW) {
                    SLOW.computeIfAbsent(generator, g -> new ConcurrentHashMap<>()).put(name, new Answer(x, z, found));
                }
            }
            if (REPORTED.add(generator.getClass().getName() + ":" + name)) {
                LOG.warn("The search of {} for the structure {} took {} ms and loaded {} chunks{}; its answer ({}) is kept for searches from nearby", generator.getClass().getName(),
                        name, millis, budget.loaded, budget.refused ? ", and got no more" : "", found == null ? "none" : "found");
            }
        }
        return found;
    }

    /** Whether legacy code may load a chunk now: always outside such a search or action, and inside while it is within its bounds. */
    public static boolean mayLoad(ServerLevel level, int chunkX, int chunkZ) {
        return RUNNING.get() == null && ACTION.get() == null || ReadyChunks.ready(level, chunkX, chunkZ) || take();
    }

    static boolean take() {
        Budget search = RUNNING.get();
        Budget action = ACTION.get();
        return (search == null || search.take()) && (action == null || action.take());
    }

    // ------------------------------------------------------------------ one explicit action

    /** What kind of action legacy code runs for, with the chunks it may load and how long that may take. */
    public enum Action {
        /** A command or a packet of a player. */
        REQUEST(MAX_CHUNKS, SLOW_MILLIS),
        /** A click with an item or on a block: common, and mostly near the player; a teleporting item looks at its few destination chunks. */
        CLICK(16, 2_000),
        /** A teleporter placing a traveller: the old game's portal search looked 128 blocks around (17 by 17 chunks), mods' own up to 200 (26 by 26). */
        ARRIVAL(700, 30_000);

        final int chunks;
        final long millis;

        Action(int chunks, long millis) {
            this.chunks = chunks;
            this.millis = millis;
        }
    }

    /** Runs {@code work} with reads of unloaded chunks loading them, within the action's bounds; an action inside another one has its own. */
    public static <T> T action(Action kind, Supplier<T> work) {
        return action(kind, (PlayerLoads) null, work);
    }

    /** An action inside one of a player's (the command or the teleporter a packet runs) counts as the player's too. */
    static <T> T action(Action kind, PlayerLoads player, Supplier<T> work) {
        Budget outer = ACTION.get();
        Budget budget = new Budget(kind.chunks, kind.millis, kind, player != null || outer == null ? player : outer.player);
        ACTION.set(budget);
        try {
            return work.get();
        } finally {
            if (outer == null) ACTION.remove();
            else ACTION.set(outer);
            if (budget.refused && REPORTED.add("action:" + kind)) {
                LOG.warn("Legacy code run for one {} read more unloaded chunks than it may load ({} loaded, {} ms); the others read as empty",
                        kind.name().toLowerCase(java.util.Locale.ROOT), budget.loaded, budget.millis());
            }
        }
    }

    public static void action(Action kind, Runnable work) {
        action(kind, () -> {
            work.run();
            return null;
        });
    }

    /** A packet or command of a player: what it loads counts in the player's window. */
    public static <T> T request(net.minecraft.world.entity.player.Player player, Supplier<T> work) {
        return action(Action.REQUEST, PlayerLoads.of(player), work);
    }

    public static void request(net.minecraft.world.entity.player.Player player, Runnable work) {
        request(player, () -> {
            work.run();
            return null;
        });
    }

    /** The player whose window a command counts in: null for an operator's, a command block's and the console's. */
    public static net.minecraft.world.entity.player.Player asker(net.minecraft.commands.CommandSourceStack source) {
        return source.hasPermission(2) ? null : source.getPlayer();
    }

    /** A click of a real player on the server is an action; the client's, and those of the machines that click every tick, only read what is loaded. */
    public static <T> T click(net.minecraft.world.entity.player.Player player, Supplier<T> work) {
        return isClick(player) ? action(Action.CLICK, PlayerLoads.of(player), work) : work.get();
    }

    public static boolean isClick(net.minecraft.world.entity.player.Player player) {
        return player instanceof net.minecraft.server.level.ServerPlayer && !(player instanceof net.neoforged.neoforge.common.util.FakePlayer);
    }

    public static boolean inAction() {
        return ACTION.get() != null;
    }

    /** Whether the innermost action is a click. */
    public static boolean inClick() {
        Budget budget = ACTION.get();
        return budget != null && budget.kind == Action.CLICK;
    }

    /**
     * Loads a chunk a read inside an action asked for; false when there is no action, it is out of bounds, or the server is not the one waiting. The
     * action is suspended while the server thread waits: what it runs in between (chunk events, scheduled tasks) must not load chunks in turn.
     */
    public static boolean loadForAction(ServerLevel level, int chunkX, int chunkZ) {
        Budget budget = ACTION.get();
        if (budget == null || !level.getServer().isSameThread() || !level.getServer().isRunning() || !mayLoad(level, chunkX, chunkZ)) return false;
        suspended(() -> level.getChunk(chunkX, chunkZ));
        return true;
    }

    public static void suspended(Runnable work) {
        Budget budget = ACTION.get();
        ACTION.remove();
        try {
            work.run();
        } finally {
            if (budget != null) ACTION.set(budget);
        }
    }
}
