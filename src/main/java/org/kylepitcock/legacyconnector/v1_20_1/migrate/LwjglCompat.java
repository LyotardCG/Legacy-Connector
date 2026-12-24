package org.kylepitcock.legacyconnector.v1_20_1.migrate;

/**
 * LWJGL members that changed between the LWJGL a legacy version shipped and the host's (lib-calls.tsv). Kept apart from
 * {@code MiscCompat}: LWJGL is not on a dedicated server's class path, and a common helper class that names its types fails
 * verification there.
 */
public final class LwjglCompat {
    private LwjglCompat() {}

    /** LWJGL 3.2's {@code MemoryUtil.memFree(PointerBuffer)}: 3.3 frees any {@code CustomBuffer}, which a {@code PointerBuffer} is. */
    public static void memFree(org.lwjgl.PointerBuffer buffer) {
        org.lwjgl.system.MemoryUtil.memFree((org.lwjgl.system.CustomBuffer<?>) buffer);
    }
}
