package org.kylepitcock.legacyconnector.v1_16_5.client;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A 1.16 mod's raw call of an OpenGL function the core profile does not have and the layer does not emulate (loader {@code GlRemoved1165Pass}): the
 * call does nothing and answers its type's default, where LWJGL aborted the JVM. Logged once per function, with the first caller, so the next
 * function worth emulating shows in the log.
 */
public final class GlRemoved1165 {
    private GlRemoved1165() {}

    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/GL");
    private static final Set<String> SEEN = ConcurrentHashMap.newKeySet();

    public static void missing(String function, String caller) {
        if (SEEN.add(function)) {
            LOG.warn("1.16.5: {} (called by {}) is not in the core profile and not emulated: skipped (logged once)", function, caller);
        }
    }
}
