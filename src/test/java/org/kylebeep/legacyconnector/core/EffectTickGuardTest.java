package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_20_1.migrate.SoftLinkException;

/** Which failures of an effect's tick are contained (#726). */
class EffectTickGuardTest {
    @Test
    void aClientClassOnAServerAndAMissingMemberAre() {
        assertTrue(EffectTickGuard.contained(new RuntimeException("Attempted to load class net/minecraft/client/Minecraft for invalid dist DEDICATED_SERVER")));
        assertTrue(EffectTickGuard.contained(new RuntimeException("effect", new SoftLinkException("m", "a.b()V", "missing"))));
    }

    @Test
    void aModsOwnMistakeIsNot() {
        assertFalse(EffectTickGuard.contained(new NullPointerException()));
        assertFalse(EffectTickGuard.contained(new IllegalStateException("x", new RuntimeException("y"))));
    }
}
