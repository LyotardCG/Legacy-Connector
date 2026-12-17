package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.PlainTextContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;

/** Helpers of forward stage B (mc-calls.tsv) for the chat API 1.19 replaced. */
public final class Chat1182 {
    private Chat1182() {}

    /** 1.18.2's {@code Component.getContents()} answered the component's own text: a literal's text, "" for every other kind. */
    public static String contents(Component c) {
        return c != null && c.getContents() instanceof PlainTextContents text ? text.text() : "";
    }

    /** {@code ServerPlayer.sendMessage(Component, ChatType, UUID)}: GAME_INFO went to the action bar, the others to the chat. */
    public static void sendMessage(ServerPlayer player, Component message, LegacyChatType1182 type, UUID sender) {
        if (type == LegacyChatType1182.GAME_INFO) player.displayClientMessage(message, true);
        else player.sendSystemMessage(message);
    }

    /** {@code PlayerList.broadcastMessage(Component, ChatType, UUID)}. */
    public static void broadcastMessage(PlayerList list, Component message, LegacyChatType1182 type, UUID sender) {
        list.broadcastSystemMessage(message, type == LegacyChatType1182.GAME_INFO);
    }
}
