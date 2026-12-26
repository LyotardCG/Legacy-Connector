package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Helpers that translated mixin config plugins call. A plugin runs while Mixin chooses its mixins, before any game class may load: a game class loaded then
 * is closed to every mod's mixins ("was loaded too early") and the game ends. So this class names no game type; what needs one is asked in another class,
 * and only for a value that is one.
 */
public final class EarlyCalls1201 {
    private static final Set<String> PLUGIN_FAILURES = ConcurrentHashMap.newKeySet();

    private EarlyCalls1201() {}

    /** {@code (Supplier) value}; a holder, which was a supplier on Forge, is wrapped ({@link HolderCompat#supplier}). */
    public static Supplier<?> supplier(Object value) {
        return value == null || value instanceof Supplier<?> ? (Supplier<?>) value : HolderCompat.supplier(value);
    }

    /** {@code value instanceof Supplier}; a holder counts ({@link HolderCompat#isSupplier}). */
    public static boolean isSupplier(Object value) {
        return value != null && (value instanceof Supplier<?> || HolderCompat.isSupplier(value));
    }

    /** A guarded mixin config plugin callback threw ({@code MixinPluginGuard1201}): logged once per callback, the callback answers "nothing applies". */
    public static void pluginFailed(Throwable error, String callback) {
        if (PLUGIN_FAILURES.add(callback)) {
            System.err.println("[LegacyConnector] mixin config plugin callback " + callback + " threw " + error + "; the mod's mixins of that config are skipped, the game continues");
            error.printStackTrace();
        }
    }
}
