package org.kylepitcock.legacyconnector.core;

import java.util.Collections;
import java.util.Set;

/**
 * Objects vanilla built for a registration that a hook on the register call replaced with another object (BYG's 1.16 {@code MixinBlocks} registers
 * its own end stone in {@code Blocks.register} and returns it). The replaced object is never registered and no one can reach it; before 1.18.2 that
 * was harmless, and on 1.21.1 its intrusive holder fails the registry's freeze, and with it the game. The freeze leaves these out
 * ({@code MappedRegistryUnregisteredReportMixin}).
 */
public final class ReplacedRegistrations {
    private static final Set<Object> REPLACED = Collections.newSetFromMap(Collections.synchronizedMap(new java.util.WeakHashMap<>()));

    private ReplacedRegistrations() {}

    /** Notes that the register call for {@code built} answered {@code registered}: a different object means a hook replaced it. */
    public static <T> T note(T built, T registered) {
        if (built != null && registered != built) REPLACED.add(built);
        return registered;
    }

    public static boolean replaced(Object value) {
        return value != null && REPLACED.contains(value);
    }

    /** For tests: forget every note. */
    public static void clear() {
        REPLACED.clear();
    }
}
