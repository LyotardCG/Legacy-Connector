package org.kylepitcock.legacyconnector.v1_16_5.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.client.resources.sounds.SoundInstance;
import org.junit.jupiter.api.Test;

/** 1.16 {@code AbstractSoundInstance.priority} / {@code hasPriority()} (stage A1 rows send them to {@link SoundPriority1165}). */
class SoundPriority1165Test {
    private static SoundInstance sound() {
        return (SoundInstance) java.lang.reflect.Proxy.newProxyInstance(SoundInstance.class.getClassLoader(), new Class<?>[] {SoundInstance.class},
                (proxy, method, args) -> method.getName().equals("hashCode") ? System.identityHashCode(proxy) : method.getName().equals("equals") ? proxy == args[0] : null);
    }

    @Test
    void theFlagASoundSetsIsReadBackPerInstance() {
        SoundInstance a = sound(), b = sound();
        assertFalse(SoundPriority1165.priority(a)); // 1.16's default
        SoundPriority1165.setPriority(a, true);
        assertTrue(SoundPriority1165.priority(a));
        assertFalse(SoundPriority1165.priority(b));
        SoundPriority1165.setPriority(a, false);
        assertFalse(SoundPriority1165.priority(a));
    }
}
