package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import org.apache.logging.log4j.core.script.AbstractScript;
import org.apache.logging.log4j.core.script.ScriptManager;

/**
 * log4j-core members whose signature changed between the log4j Minecraft 1.18-1.19.2 shipped (2.17) and the one 1.21.1 ships (stage C rows in
 * {@code forward/1.19.2/mc-calls.tsv}).
 */
public final class Log4j1192 {
    private Log4j1192() {}

    /**
     * {@code ScriptManager.addScript(script)}, which returned nothing in 2.17. 2.19 answers whether the script was registered (false when no engine
     * runs its language, as 2.17 logged and skipped, or when the language is not among the allowed ones, a check 2.19 added); the answer is dropped
     * as the caller never had it. A script left out is reported by log4j itself.
     */
    public static void addScript(ScriptManager manager, AbstractScript script) {
        manager.addScript(script);
    }
}
