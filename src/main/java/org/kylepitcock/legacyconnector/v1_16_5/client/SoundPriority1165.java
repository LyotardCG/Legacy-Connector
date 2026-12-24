package org.kylepitcock.legacyconnector.v1_16_5.client;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 1.16's {@code AbstractSoundInstance.priority} and {@code SoundInstance.hasPriority()}, removed in 1.17 together with the flag (1.21.1's sound engine
 * has no priority sounds). Mods' sound subclasses set it in their constructors; the value is kept per instance so a mod reading it back gets what it set
 * (1.16's default: false). The receiver is typed Object, not a client class, so the verifier of a caller (a common class too) loads no sound class.
 */
public final class SoundPriority1165 {
    private static final Map<Object, Boolean> PRIORITY = Collections.synchronizedMap(new WeakHashMap<>());

    private SoundPriority1165() {}

    /** {@code sound.priority} read, and {@code sound.hasPriority()}. */
    public static boolean priority(Object sound) {
        return Boolean.TRUE.equals(PRIORITY.get(sound));
    }

    /** {@code sound.priority = value}. */
    public static void setPriority(Object sound, boolean value) {
        if (value) PRIORITY.put(sound, Boolean.TRUE);
        else PRIORITY.remove(sound);
    }
}
