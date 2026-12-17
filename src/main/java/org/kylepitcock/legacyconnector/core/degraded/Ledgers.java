package org.kylepitcock.legacyconnector.core.degraded;

/** The part of upstream's ledgers the Forge port uses: swallowed failures go to the degraded report as failed legacy calls. */
public final class Ledgers {
    private Ledgers() {}

    /**
     * A failure the layer swallowed. {@code site} says where; {@code legacy} is the legacy object or class involved (names the mod), or null
     * to take the mod from the exception's stack.
     */
    public static void swallowed(String site, Object legacy, Throwable t) {
        try {
            if (t == null) return;
            Class<?> cls = legacy instanceof Class<?> c ? c : legacy == null ? null : legacy.getClass();
            String owner = cls != null ? DegradedOwners.of(cls) : Degraded.OTHER;
            String key = site + (cls == null ? "" : " of " + cls.getName()) + ": " + t.getClass().getName();
            Degraded.note(Degraded.Category.LEGACY_CALL, owner, key, () -> key + ": " + t);
        } catch (RuntimeException | LinkageError ignored) {
            // the ledger never breaks the caller
        }
    }
}
