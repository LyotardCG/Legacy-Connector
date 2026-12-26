package legacyconnector.v1_6_4.cpw.mods.fml.common.network;

import legacyconnector.v1_6_4.net.minecraft.network.packet.Packet3Chat;
import legacyconnector.v1_7_10.net.minecraft.network.INetHandler;

/**
 * FML 1.4.7 to 1.6.4: sees every chat packet before the game does and may change or replace it ({@link NetworkRegistry#registerChatListener}).
 * {@code serverChat} gets what a player sent (commands with their slash), {@code clientChat} what the server sent to this client: a message as
 * json for a 1.6.4 mod, as plain text for older ones. Null drops the packet.
 */
public interface IChatListener {
    Packet3Chat serverChat(INetHandler handler, Packet3Chat message);

    Packet3Chat clientChat(INetHandler handler, Packet3Chat message);
}
