package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A legacy mixin's {@code @Inject} handler on the loot stand-in ({@link LegacyLootData}) runs inside a guard the loader adds ({@code Mixin1201.guardLootHooks}):
 * when it throws, the loot tables' JSON it was handed is put back as it was before the handler ran, the failure is logged once per handler with the mod's
 * mixin, and the load goes on with the next hook. Forge would have failed the reload; dropping the tables after the failure would be worse.
 */
public final class LootHookGuard1201 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Loot");
    private static final Set<String> SEEN = ConcurrentHashMap.newKeySet();

    private LootHookGuard1201() {}

    /** Before the handler: a deep copy of the tables' JSON it is handed (null when it is not a map of JSON). */
    public static Object snapshot(Object json) {
        if (!(json instanceof Map<?, ?> map)) return null;
        Map<Object, Object> copy = new LinkedHashMap<>();
        for (Map.Entry<?, ?> e : map.entrySet()) {
            Object v = e.getValue();
            copy.put(e.getKey(), v instanceof com.google.gson.JsonElement j ? j.deepCopy() : v);
        }
        return copy;
    }

    /** The handler threw: the JSON as it was before it, the failure logged once per handler. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void failed(Throwable t, String handler, Object json, Object snapshot) {
        if (json instanceof Map map && snapshot instanceof Map before) {
            try {
                map.clear();
                map.putAll(before);
            } catch (RuntimeException e) {
                t.addSuppressed(e);
            }
        }
        if (SEEN.add(handler)) LOG.error("Legacy loot table hook {} failed; the loot tables are kept as they were before it (logged once)", handler, t);
    }
}
