package org.kylebeep.legacyconnector.v1_15_2.migrate;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.LootTableLoadEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.kylebeep.legacyconnector.compat.jdk.ReflectionCompat;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Loot table handlers of 1.13 to 1.15 mods that ask for the server ({@code LogicalSidedProvider.get(SERVER)}). Those versions read a world's loot tables
 * with the server running; since 1.16 they are read before it exists, and NeoForge answers with an exception. The handler of such a mod is run again for the
 * same table when the server is reachable, before the world's levels load, with the table open for changes.
 */
public final class LootAfterStart1152 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/1.15.2");
    private static final String PROVIDER = "net.neoforged.neoforge.common.util.LogicalSidedProvider";

    private record Waiting(String modId, LootTableLoadEvent event, Runnable handler) {}

    private static final List<Waiting> WAITING = new ArrayList<>();
    private static boolean listening;

    private LootAfterStart1152() {}

    /** Whether {@code failure} is the missing server of a mod from before 1.16; {@code handler} then runs when there is one. */
    public static boolean later(String modId, String sourceVersion, LootTableLoadEvent event, Throwable failure, Runnable handler) {
        if (!org.kylebeep.legacyconnector.v1_20_1.Forge1201Runtime.before1165(sourceVersion)) return false;
        if (ServerLifecycleHooks.getCurrentServer() != null || !askedForServer(failure)) return false;
        synchronized (WAITING) {
            WAITING.add(new Waiting(modId, event, handler));
            if (!listening) {
                listening = true;
                NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (ServerAboutToStartEvent e) -> run());
            }
        }
        return true;
    }

    /** The provider threw, or what it was given (NeoForge's placeholder before the first server, nothing after a stopped one). */
    static boolean askedForServer(Throwable failure) {
        StackTraceElement[] stack = failure.getStackTrace();
        for (int i = 0; i < Math.min(4, stack.length); i++) if (stack[i].getClassName().equals(PROVIDER)) return true;
        return false;
    }

    private static void run() {
        List<Waiting> now;
        synchronized (WAITING) {
            now = List.copyOf(WAITING);
            WAITING.clear();
        }
        for (Waiting w : now) {
            LootTable table = w.event.getTable();
            boolean frozen = table.isFrozen();
            try {
                if (frozen) open(table);
                w.handler.run();
                if (w.event.getTable() != table) LOG.warn("Mod {} replaced the loot table {} after it was read; the table stays", w.modId, w.event.getName());
            } catch (RuntimeException | LinkageError | ReflectiveOperationException e) {
                LOG.error("Legacy mod {} failed to change the loot table {}", w.modId, w.event.getName(), e);
            } finally {
                if (frozen) table.freeze();
            }
        }
    }

    private static void open(LootTable table) throws ReflectiveOperationException {
        set(LootTable.class, table);
        for (LootPool pool : table.pools) set(LootPool.class, pool);
    }

    private static void set(Class<?> type, Object target) throws ReflectiveOperationException {
        Field f = type.getDeclaredField("isFrozen");
        f.setAccessible(true);
        ReflectionCompat.setBoolean(f, target, false);
    }
}
