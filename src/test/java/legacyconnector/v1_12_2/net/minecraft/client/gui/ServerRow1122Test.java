package legacyconnector.v1_12_2.net.minecraft.client.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ServerRow1122Test {
    /** The steps of 1.12.2's ServerListEntryNormal. */
    @Test void theBarsOfAConnection() {
        long[] pings = {0, 149, 150, 299, 300, 599, 600, 999, 1000, 30000, -1};
        int[] rows = {0, 0, 1, 1, 2, 2, 3, 3, 4, 4, 5};
        for (int i = 0; i < pings.length; i++) assertEquals(rows[i], ServerListEntryNormal.mcc$bars(pings[i]), pings[i] + " ms");
    }

    @Test void theVersionIsTheRunningGames() {
        assertEquals(0, ServerListEntryNormal.mcc$versionDiffers(767, 767, true));
        assertEquals(0, ServerListEntryNormal.mcc$versionDiffers(340, 767, false)); // not asked yet
        assertTrue(ServerListEntryNormal.mcc$versionDiffers(340, 767, true) < 0); // a server that runs 1.12.2
        assertTrue(ServerListEntryNormal.mcc$versionDiffers(768, 767, true) > 0);
        assertTrue(ServerListEntryNormal.mcc$versionDiffers(47, 767, true) < 0);
    }
}
