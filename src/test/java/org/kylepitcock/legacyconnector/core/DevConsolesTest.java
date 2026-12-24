package org.kylepitcock.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

/** A failed console call shows its cause in its own message: a client scenario's answer is "error: " + that exception. */
class DevConsolesTest {
    @Test
    void failureMessageCarriesTheCause() {
        RuntimeException cause = new IllegalStateException("Accessing LegacyRandomSource from multiple threads");
        IllegalStateException e = DevConsoles.failed("DevScript.eval", cause);
        assertEquals("DevScript.eval failed: java.lang.IllegalStateException: Accessing LegacyRandomSource from multiple threads", e.getMessage());
        assertSame(cause, e.getCause());
    }

    @Test
    void failureWithoutCause() {
        assertEquals("DevScript.eval failed", DevConsoles.failed("DevScript.eval", null).getMessage());
    }
}
