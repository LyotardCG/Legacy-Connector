package org.kylebeep.legacyconnector.v1_18_2.migrate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Only mounts of 1.13 to 1.18.2 are asked {@code canBeControlledByRider} besides {@code getControllingPassenger}. */
class RiderControl1182Test {
    @Test
    void theVersionsThatAskedBoth() {
        for (String v : new String[] {"1.13.2", "1.14.4", "1.15.2", "1.16.5", "1.17.1", "1.18", "1.18.2"}) assertTrue(RiderControl1182.askedTwice(v), v);
        for (String v : new String[] {"", "1.1", "1.12.2", "1.19", "1.19.2", "1.20.1", "1.7.10"}) assertFalse(RiderControl1182.askedTwice(v), v);
    }
}
