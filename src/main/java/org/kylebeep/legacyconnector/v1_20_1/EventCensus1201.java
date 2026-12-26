package org.kylebeep.legacyconnector.v1_20_1;

import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import org.kylebeep.legacyconnector.core.degraded.Degraded;
import org.kylebeep.legacyconnector.core.degraded.DegradedOwners;
import org.kylebeep.legacyconnector.v1_20_1.migrate.ModOwners1201;

/**
 * The runtime side of the audit finding {@code event-never-posted} for 1.13.2 to 1.20.1 mods: handlers of an old Forge event that only the layer can post
 * (its class is one of the layer's own), and that did not come while the game ran. NeoForge's and the mods' own events are left alone: whether those come is
 * not the layer's doing. One listener per bus and event class notes the first time it is posted; {@code legacyconnector-degraded.txt} lists the rest under
 * {@link Degraded.Category#EVENT_NEVER_POSTED}, the heading the 1.7.10 and 1.12.2 buses use.
 */
public final class EventCensus1201 {
    private static final class Watched {
        final Map<String, Long> handlers = new HashMap<>();
        volatile boolean posted;
    }

    private static final Map<IEventBus, Map<Class<?>, Watched>> BUSES = new IdentityHashMap<>();
    private static Set<List<String>> listed = new HashSet<>();

    static {
        Degraded.addFlushHook(EventCensus1201::list);
    }

    private EventCensus1201() {}

    /** An event class of the layer: the old Forge events that NeoForge has no class for. */
    static boolean ours(Class<?> type) {
        String n = type.getName();
        return n.startsWith("legacyconnector.") || n.startsWith("org.kylebeep.legacyconnector.");
    }

    /** A handler was added. {@code owner}: the mod's object or class, or null (the mod that is loading). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    static void subscribed(IEventBus bus, Class<? extends Event> type, Object owner) {
        if (!ours(type)) return;
        Watched watched;
        boolean first;
        synchronized (BUSES) {
            Map<Class<?>, Watched> types = BUSES.computeIfAbsent(bus, b -> new HashMap<>());
            first = !types.containsKey(type);
            watched = types.computeIfAbsent(type, t -> new Watched());
            watched.handlers.merge(mod(owner), 1L, Long::sum);
        }
        if (!first) return;
        Consumer<Event> seen = e -> watched.posted = true;
        bus.addListener(EventPriority.HIGHEST, true, (Class) type, (Consumer) seen);
    }

    private static String mod(Object owner) {
        Class<?> c = owner == null ? null : owner instanceof Class<?> k ? k : owner.getClass();
        String mod = c == null ? LoadGuard1201.activeMod() : ModOwners1201.of(c);
        return mod != null ? mod : DegradedOwners.of(c);
    }

    /** Before the ledger is written: the handlers of the events that have not come yet; an event that came since the last time is taken off. */
    private static void list() {
        Map<List<String>, Long> now = new HashMap<>();
        synchronized (BUSES) {
            for (Map<Class<?>, Watched> types : BUSES.values()) {
                types.forEach((type, w) -> {
                    if (!w.posted) w.handlers.forEach((mod, n) -> now.merge(List.of(mod, type.getName()), n, Long::sum));
                });
            }
            for (List<String> old : listed) if (!now.containsKey(old)) Degraded.set(Degraded.Category.EVENT_NEVER_POSTED, old.get(0), old.get(1), 0, () -> "");
            listed = new HashSet<>(now.keySet());
        }
        now.forEach((k, n) -> Degraded.set(Degraded.Category.EVENT_NEVER_POSTED, k.get(0), k.get(1), n,
                () -> "handlers (the count) of an old Forge event that was not posted: what it reports may not have happened while the game ran"));
    }
}
