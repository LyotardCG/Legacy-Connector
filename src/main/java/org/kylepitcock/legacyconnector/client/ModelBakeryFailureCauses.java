package org.kylepitcock.legacyconnector.client;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The innermost causes of models that failed to bake ({@code ModelBakeryFailureCauseMixin}): the game logs only the outer exception's text. Each distinct
 * cause (its class, message and the frame that threw it) is logged once with its stack, at most {@link #LIMIT} per JVM, so a wrapped failure of thousands
 * of models (every pane of a connected glass mod) costs a handful of lines.
 */
public final class ModelBakeryFailureCauses {
    static final int LIMIT = 20;
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Models");
    private static final Set<String> SEEN = ConcurrentHashMap.newKeySet();

    private ModelBakeryFailureCauses() {}

    /** The innermost cause of {@code t} (itself when it has none), stopping at a cause chain that loops. */
    public static Throwable root(Throwable t) {
        Throwable r = t;
        for (int i = 0; i < 32 && r.getCause() != null && r.getCause() != r; i++) r = r.getCause();
        return r;
    }

    /** What makes a cause distinct: its class, its message and where it was thrown. */
    static String key(Throwable root) {
        StackTraceElement[] st = root.getStackTrace();
        return root.getClass().getName() + "|" + root.getMessage() + "|" + (st.length > 0 ? st[0] : "");
    }

    /** Logs the innermost cause of a failed bake unless that cause was logged already; true when it was logged now. */
    public static boolean report(Object model, Throwable failure) {
        Throwable root = root(failure);
        if (root == failure) return false; // the game's line already said all there is
        if (SEEN.size() >= LIMIT) return false;
        if (!SEEN.add(key(root))) return false;
        LOG.warn("Model {} failed to bake; the cause under \"{}\":", model, failure.getMessage(), root);
        return true;
    }
}
