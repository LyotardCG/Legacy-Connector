package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/**
 * A hosted 1.20.1 mod whose id a well-known native mod uses loads under {@code <id>_legacy}; legacy code that asks {@code ModList} for the original id
 * finds it, also when the id reaches the call as a value (a mod's own {@code isModLoaded(String)} helper) that the loader's constant rewrite cannot see.
 */
class ReservedModIds1201Test {
    @Test
    void reservedIdsAnswerTheirHostedId() {
        assertEquals("computercraft_legacy", ForgeApiTail1201.reservedHostId("computercraft"));
        assertEquals("journeymap_legacy", ForgeApiTail1201.reservedHostId("journeymap"));
        assertEquals("computercraft_legacy", ForgeApiTail1201.reservedHostId("ComputerCraft"));
    }

    @Test
    void otherIdsHaveNone() {
        assertNull(ForgeApiTail1201.reservedHostId("create"));
        assertNull(ForgeApiTail1201.reservedHostId("computercraft_legacy"));
        assertNull(ForgeApiTail1201.reservedHostId(null));
    }
}
