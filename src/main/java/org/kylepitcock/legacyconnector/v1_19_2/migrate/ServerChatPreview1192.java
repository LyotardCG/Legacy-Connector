package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;

/**
 * Forge 43's {@code ServerChatEvent.Preview}: the server decorating the chat preview a client asked for while typing. 1.19.3 removed chat preview, so
 * nothing posts this event; a mod's listener for it registers and never runs (Forge for 1.19.3+ did the same when it dropped the class). The message
 * sent is the one chat event, {@code ServerChatEvent}. Row: forward/1.19.2/forge-classes.tsv.
 */
public class ServerChatPreview1192 extends Event implements ICancellableEvent {
    private final ServerPlayer player;
    private final String username;
    private final String rawText;
    private Component message;

    public ServerChatPreview1192(ServerPlayer player, String rawText, Component message) {
        this.player = player;
        this.username = player.getGameProfile().getName();
        this.rawText = rawText;
        this.message = message;
    }

    public ServerPlayer getPlayer() {
        return player;
    }

    public String getUsername() {
        return username;
    }

    public String getRawText() {
        return rawText;
    }

    public Component getMessage() {
        return message;
    }

    public void setMessage(Component message) {
        this.message = message;
    }

    public boolean canChangeMessage() {
        return true;
    }
}
