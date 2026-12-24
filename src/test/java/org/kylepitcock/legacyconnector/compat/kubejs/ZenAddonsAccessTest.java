package org.kylepitcock.legacyconnector.compat.kubejs;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import org.junit.jupiter.api.Test;

/** Scripts can reach public members only: none of them registers a class by its name. */
class ZenAddonsAccessTest {
    @Test
    void classNamesAreNotRegisteredThroughPublicMethods() {
        boolean seen = false;
        for (Method m : ZenAddons.class.getDeclaredMethods()) {
            if (!m.getName().equals("registerName") && !m.getName().equals("registerExpansion")) continue;
            seen = true;
            assertFalse(Modifier.isPublic(m.getModifiers()), m.toString());
        }
        assertTrue(seen);
    }
}
