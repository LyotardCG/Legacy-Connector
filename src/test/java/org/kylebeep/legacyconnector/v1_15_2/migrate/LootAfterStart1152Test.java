package org.kylebeep.legacyconnector.v1_15_2.migrate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.neoforged.fml.LogicalSide;
import net.neoforged.neoforge.common.util.LogicalSidedProvider;
import org.junit.jupiter.api.Test;

/** Only a handler that failed for want of the server runs again; any other failure is the mod's own. */
class LootAfterStart1152Test {
    @Test
    void theMissingServerIsTold() {
        assertTrue(LootAfterStart1152.askedForServer(assertThrows(RuntimeException.class, () -> LogicalSidedProvider.WORKQUEUE.get(LogicalSide.SERVER))));
        assertFalse(LootAfterStart1152.askedForServer(new IllegalStateException("Unable to access server yet")));
    }
}
