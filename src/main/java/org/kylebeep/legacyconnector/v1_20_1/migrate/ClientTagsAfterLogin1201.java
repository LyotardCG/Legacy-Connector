package org.kylebeep.legacyconnector.v1_20_1.migrate;

import net.minecraft.core.RegistryAccess;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.TagsUpdatedEvent;

/**
 * Until 1.20.1 a client received the server's tags in the play phase, after it logged in, and Forge posted the client's {@code TagsUpdatedEvent}
 * then. 1.20.2 moved the tags into the configuration phase, so NeoForge 1.21.1 posts it before {@code ClientPlayerNetworkEvent.LoggingIn}. Legacy
 * mods that start on login plus tags (JEI 9-15 waits for login, tags and recipes, in any order but after login) never saw the tags and started only
 * when a container screen opened. The update that came before login is posted once more right after it, as it came in the old order.
 */
public final class ClientTagsAfterLogin1201 {
    private static RegistryAccess pending;
    private static boolean pendingIntegrated;
    private static boolean reposting;

    private ClientTagsAfterLogin1201() {}

    public static void install() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (TagsUpdatedEvent e) -> {
            if (reposting || e.getUpdateCause() != TagsUpdatedEvent.UpdateCause.CLIENT_PACKET_RECEIVED) return;
            pending = e.getRegistryAccess();
            pendingIntegrated = !e.shouldUpdateStaticData();
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (ClientPlayerNetworkEvent.LoggingIn e) -> repost());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> pending = null);
    }

    /** Whether the {@code TagsUpdatedEvent} being posted is the repeat for legacy mods (another API's event made from it must not fire again). */
    public static boolean isRepeating() {
        return reposting;
    }

    static void repost() {
        RegistryAccess access = pending;
        pending = null;
        if (access == null) return;
        reposting = true;
        try {
            NeoForge.EVENT_BUS.post(new TagsUpdatedEvent(access, true, pendingIntegrated));
        } finally {
            reposting = false;
        }
    }
}
