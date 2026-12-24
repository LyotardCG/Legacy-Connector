package org.kylepitcock.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** A mod's own "wrong version of my library" check is reported in plain words, not as a layer defect. */
class VersionRefusedTest {
    static final class VersionMismatchException extends RuntimeException {
        VersionMismatchException(String m) {
            super(m);
        }
    }

    @Test
    void exceptionNamedForVersionMismatch() {
        assertTrue(LegacyModException.versionRefused(new RuntimeException("x", new VersionMismatchException("a"))));
    }

    @Test
    void messageSaysVersionsMustMatch() {
        assertTrue(LegacyModException.versionRefused(new IllegalStateException("The major version numbers must match!")));
        assertTrue(LegacyModException.plainReason(new IllegalStateException("The major version numbers must match!")).contains("matching version"));
    }

    @Test
    void otherFailuresAreNotVersionRefusals() {
        assertFalse(LegacyModException.versionRefused(new NullPointerException("boom")));
    }
}
