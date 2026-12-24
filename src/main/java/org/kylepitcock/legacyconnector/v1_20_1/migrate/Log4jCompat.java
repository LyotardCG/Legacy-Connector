package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import org.apache.logging.log4j.core.script.AbstractScript;
import org.apache.logging.log4j.core.script.ScriptManager;

/** Calls into Log4j 2 whose shape changed between Forge 1.20.1's Log4j (2.19) and the one NeoForge 1.21.1 runs. */
public final class Log4jCompat {
    private Log4jCompat() {
    }

    /** {@code ScriptManager.addScript(AbstractScript)} returned nothing in 2.19; it now answers whether the script was added. */
    public static void addScript(ScriptManager manager, AbstractScript script) {
        manager.addScript(script);
    }
}
