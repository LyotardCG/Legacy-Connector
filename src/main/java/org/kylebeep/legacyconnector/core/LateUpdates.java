package org.kylebeep.legacyconnector.core;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;

/**
 * Block updates a legacy mod scheduled that the modern game's own scheduled tick does not stand for (a vanilla crop grows in its random tick now).
 * They wait as in the original's {@code WorldServer}: one per position and block, in the order of their time, and one that is due runs only while its
 * block still stands there. (A {@code TickTask} of the server is no such timer: it runs as soon as the server has time to spare.)
 */
public final class LateUpdates {
    private LateUpdates() {}

    private record Due(BlockPos pos, Block block, long time, long order, Runnable update) {}

    private record Key(BlockPos pos, Block block) {}

    private static final class Queue {
        final PriorityQueue<Due> due = new PriorityQueue<>((a, b) -> a.time != b.time ? Long.compare(a.time, b.time) : Long.compare(a.order, b.order));
        final Set<Key> keys = new HashSet<>();
    }

    private static final Map<ServerLevel, Queue> QUEUES = new WeakHashMap<>();
    private static long order;
    private static boolean listening;

    /** Lets {@code update} run in {@code delay} ticks, unless one for this block at this place waits already. */
    public static void add(ServerLevel level, BlockPos pos, Block block, int delay, Runnable update) {
        synchronized (QUEUES) {
            if (!listening) {
                listening = true;
                net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((org.kylebeep.legacyconnector.forge.compat.event.TickEvents.LevelTickEvent.Post e) -> {
                    if (e.getLevel() instanceof ServerLevel server) run(server, server.getGameTime());
                });
                // an update holds its level: one still waiting would keep the whole world after it closed
                net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.level.LevelEvent.Unload e) -> {
                    if (e.getLevel() instanceof ServerLevel server) forget(server);
                });
                net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.server.ServerStoppedEvent e) -> forget(null));
            }
            var queue = QUEUES.computeIfAbsent(level, l -> new Queue());
            BlockPos at = pos.immutable();
            if (queue.keys.add(new Key(at, block))) queue.due.add(new Due(at, block, level.getGameTime() + Math.max(0, delay), order++, update));
        }
    }

    /** Whether an update of this block waits at {@code pos}. */
    public static boolean waits(ServerLevel level, BlockPos pos, Block block) {
        synchronized (QUEUES) {
            var queue = QUEUES.get(level);
            return queue != null && queue.keys.contains(new Key(pos.immutable(), block));
        }
    }

    /** Drops what waits in a level, or in all of them (null). */
    static void forget(ServerLevel level) {
        synchronized (QUEUES) {
            if (level == null) QUEUES.clear();
            else QUEUES.remove(level);
        }
    }

    static void run(ServerLevel level, long now) {
        List<Due> due = null;
        synchronized (QUEUES) {
            var queue = QUEUES.get(level);
            if (queue == null) return;
            while (!queue.due.isEmpty() && queue.due.peek().time <= now) {
                if (due == null) due = new ArrayList<>();
                Due d = queue.due.poll();
                queue.keys.remove(new Key(d.pos, d.block));
                due.add(d);
            }
        }
        if (due == null) return;
        for (Due d : due) {
            if (!level.isLoaded(d.pos) || !level.getBlockState(d.pos).is(d.block)) continue;
            try {
                d.update.run();
            } catch (RuntimeException e) {
                org.slf4j.LoggerFactory.getLogger("LegacyConnector/Ticks").debug("Scheduled update of {} at {} failed", d.block, d.pos, e);
            }
        }
    }
}
