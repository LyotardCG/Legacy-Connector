package org.kylebeep.legacyconnector.v1_20_1.migrate;

import org.kylebeep.legacyconnector.core.degraded.Degraded;

/**
 * The runtime side of the audit finding {@code facade-stub}: a method of the layer's old Forge API that 1.21.1 has nothing for calls {@link #hit} as its only
 * content, so the report of a session says which of them a mod really called. The shim index still counts such a method as a stub
 * ({@code ShimLivenessGenerator}). Only for methods whose missing effect a mod can notice, and not for ones called every tick: the stack is read on each call.
 */
public final class Stubs1201 {
    private Stubs1201() {}

    /** {@code member}: class and method, in the way the link report names them ({@code ListenerList.register}). */
    public static void hit(String member) {
        Degraded.note(Degraded.Category.STUB_HIT, SoftLink1201Runtime.callerMod(), member, "the old Forge method does nothing in 1.21.1");
    }
}
