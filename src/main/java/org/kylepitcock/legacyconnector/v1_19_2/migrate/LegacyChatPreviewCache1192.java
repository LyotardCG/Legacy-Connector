package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.ServerChatEvent;

/**
 * 1.19.2's {@code ChatPreviewCache} of a player's connection (removed with chat previews in 1.19.3): the component the server shows a message as when
 * it arrives. A mod sets it right before it hands the player's signed message to {@code handleChat} (an item shared in chat shows as the item). 1.21.1
 * decorates a chat message on the server after it checked the signature of the plain text ({@code ServerChatEvent}), so the preview becomes that
 * decoration: the message's signature is still checked as for any chat message, only the component it shows as changes, as with a 1.21.1 decorator.
 */
public final class LegacyChatPreviewCache1192 {
    private static final Map<ServerGamePacketListenerImpl, LegacyChatPreviewCache1192> CACHES = new WeakHashMap<>();
    private static volatile boolean listening;

    private String query;
    private Component preview;

    /** {@code ((ServerGamePacketListenerImpl) listener).chatPreviewCache}: the connection's cache. */
    public static LegacyChatPreviewCache1192 of(ServerGamePacketListenerImpl listener) {
        listen();
        synchronized (CACHES) {
            return CACHES.computeIfAbsent(listener, l -> new LegacyChatPreviewCache1192());
        }
    }

    private static void listen() {
        if (listening) return;
        synchronized (CACHES) {
            if (listening) return;
            NeoForge.EVENT_BUS.addListener(LegacyChatPreviewCache1192::decorate);
            listening = true;
        }
    }

    private static void decorate(ServerChatEvent event) {
        ServerPlayer player = event.getPlayer();
        LegacyChatPreviewCache1192 cache;
        synchronized (CACHES) {
            cache = player.connection == null ? null : CACHES.get(player.connection);
        }
        if (cache == null) return;
        Component preview = cache.pull(event.getRawText());
        if (preview != null) event.setMessage(preview);
    }

    public synchronized void set(String query, Component preview) {
        this.query = query;
        this.preview = preview;
    }

    /** The preview of the message, once (null when the message is not the one previewed). */
    public synchronized Component pull(String query) {
        if (this.query == null || !this.query.equals(query)) return null;
        Component p = preview;
        this.query = null;
        this.preview = null;
        return p;
    }
}
