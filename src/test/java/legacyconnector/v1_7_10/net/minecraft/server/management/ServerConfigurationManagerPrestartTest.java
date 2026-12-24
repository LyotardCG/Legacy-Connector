package legacyconnector.v1_7_10.net.minecraft.server.management;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.server.MinecraftServer;
import org.junit.jupiter.api.Test;

/**
 * The player manager of a server with no modern server behind it (the stand-in mods see while they load, a mod's own server subclass)
 * answers like an empty server: 1.7.10 had no players then. Player API lists the server players when a mod registers a player base in init
 * (Smart Moving), through reflection on {@code playerEntityList}.
 */
class ServerConfigurationManagerPrestartTest {
    @Test
    void aServerWithoutAModernServerHasNoPlayers() {
        ServerConfigurationManager m = new MinecraftServer(null, null).getConfigurationManager();
        assertTrue(ServerConfigurationManager.mcc$get$playerEntityList(m).isEmpty());
        assertEquals(0, m.getOppedPlayerNames().length);
        assertNull(m.getPlayerByUsername("anyone"));
        assertFalse(m.isPlayerOpped("anyone"));
    }
}
