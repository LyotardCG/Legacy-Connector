package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A legacy mixin's handler on vanilla's data fixing ({@code net.minecraft.util.datafix}) runs inside a guard the loader adds
 * ({@code Mixin1201.guardDataFix}): an exception it throws is logged once per handler and vanilla's own result stands, so a mod's data-fix hook can never
 * fail vanilla's loading of a save, a structure template or a chunk.
 */
public final class DataFixGuard1201 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/DataFix");
    private static final Set<String> SEEN = ConcurrentHashMap.newKeySet();

    private DataFixGuard1201() {}

    public static void failed(Throwable t, String handler) {
        if (SEEN.add(handler)) LOG.error("Legacy mixin handler {} failed on vanilla data fixing; vanilla's result is kept (logged once)", handler, t);
    }
}
