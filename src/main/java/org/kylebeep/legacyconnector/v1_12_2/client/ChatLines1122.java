package org.kylebeep.legacyconnector.v1_12_2.client;

import org.kylebeep.legacyconnector.core.commands.NativeCommands;
import org.kylebeep.legacyconnector.core.commands.OldCommandLine;
import org.kylebeep.legacyconnector.v1_12_2.bridge.OldCommands1122;

/** Chat lines of 1.12.2 mods on their way to the server. */
public final class ChatLines1122 {
    private ChatLines1122() {}

    /** A line with a slash goes as a command. {@code typed}: by the player, whose words are the game's; a mod's own are of 1.12.2 ({@code /give Bob wool 1 14}). */
    public static void send(String message, boolean typed) {
        var connection = net.minecraft.client.Minecraft.getInstance().getConnection();
        if (connection == null || message == null) return;
        if (!message.startsWith("/")) connection.sendChat(message);
        else connection.sendCommand(typed ? message.substring(1) : OldCommandLine.sent(message,
                command -> NativeCommands.understands(connection.getCommands(), connection.getSuggestionsProvider(), command), OldCommands1122::translate));
    }
}
