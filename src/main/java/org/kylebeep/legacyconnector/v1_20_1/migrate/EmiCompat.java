package org.kylebeep.legacyconnector.v1_20_1.migrate;

import org.slf4j.LoggerFactory;

/** Calls into EMI 1.1 for 1.20.1 whose 1.21.1 build has them no more ({@code lib-calls.tsv}). */
public final class EmiCompat {
    private EmiCompat() {}

    /** {@code EmiReloadLog.error(Throwable)}: a plugin's failure, for the log. */
    public static void error(Throwable failure) {
        LoggerFactory.getLogger("EMI").error("A recipe page plugin failed", failure);
    }
}
