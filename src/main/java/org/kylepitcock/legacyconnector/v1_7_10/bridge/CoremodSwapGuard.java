package org.kylepitcock.legacyconnector.v1_7_10.bridge;

/**
 * The one-shot guard of an in-place coremod swap (loader {@code CoremodInPlaceSwaps}). A coremod that replaced a Minecraft method kept its original body
 * as an added method (Player API's {@code localOnUpdate()}); on the shim class that method arms the guard and calls the method, whose HEAD injection
 * consumes it and lets the shim's own body run instead of the coremod's dispatch. Per thread; the armed call is the next one on that thread, so one slot
 * is enough, and the moved original disarms it again when it returns or throws (a subclass override that never reaches the shim method).
 */
public final class CoremodSwapGuard {
    private static final ThreadLocal<Object[]> ARMED = new ThreadLocal<>();

    private CoremodSwapGuard() {}

    /** The next call of {@code method} ({@code name+desc}) on {@code self} runs the shim's body. */
    public static void arm(Object self, String method) {
        ARMED.set(new Object[] {self, method});
    }

    /** True once, for the call {@link #arm} prepared. */
    public static boolean consume(Object self, String method) {
        Object[] armed = ARMED.get();
        if (armed == null || armed[0] != self || !armed[1].equals(method)) return false;
        ARMED.remove();
        return true;
    }

    public static void disarm() {
        ARMED.remove();
    }
}
