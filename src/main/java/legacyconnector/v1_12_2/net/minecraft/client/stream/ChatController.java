package legacyconnector.v1_12_2.net.minecraft.client.stream;

/**
 * 1.8.9's Twitch chat client. Minecraft dropped it and its library in 1.9 (Twitch closed that interface), so it is what 1.8.9's was when
 * the library could not start: it stays uninitialized, joins nothing and sends nothing.
 */
public class ChatController {
    private static final org.apache.logging.log4j.Logger LOGGER = org.apache.logging.log4j.LogManager.getLogger();

    public ChatController() {
    }

    /** Starts the library; false when that failed, which 1.8.9 logged too. */
    public boolean func_175984_n() {
        LOGGER.error("[Chat controller] Error initializing Twitch sdk: the game has no Twitch library");
        return false;
    }

    /** Joins a channel; false while the library is not started. */
    public boolean func_152986_d(String channel) {
        return false;
    }

    /** Sends a message to a channel; false while the library is not started. */
    public boolean func_175986_a(String channel, String message) {
        return false;
    }
}
