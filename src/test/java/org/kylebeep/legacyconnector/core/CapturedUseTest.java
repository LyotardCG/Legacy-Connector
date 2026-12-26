package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Which mods' block changes count although the item answered "nothing done": those from before Forge recorded them (#721). */
class CapturedUseTest {
    @Test void onlyVersionsBeforeOneSeven() {
        for (String v : new String[] {"1.0", "1.1", "1.2.5", "1.3.2", "1.4.7", "1.5.2", "1.6.4"}) assertTrue(CapturedUse.beforeCapture(v), v);
        for (String v : new String[] {"1.7.2", "1.7.10", "1.8.9", "1.10.2", "1.12.2", "1.20.1", "b1.7.3", "", "1.x"}) assertFalse(CapturedUse.beforeCapture(v), v);
        assertFalse(CapturedUse.beforeCapture(null));
    }
}
