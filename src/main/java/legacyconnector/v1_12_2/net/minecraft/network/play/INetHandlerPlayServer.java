package legacyconnector.v1_12_2.net.minecraft.network.play;

import legacyconnector.v1_12_2.net.minecraft.network.INetHandler;

/** The server's handler of a player's packets. */
public interface INetHandlerPlayServer extends INetHandler {
    /** A chat line or command of the player. */
    default void processChatMessage(legacyconnector.v1_12_2.net.minecraft.network.play.client.CPacketChatMessage packet) {
    }

    // the packets a mod builds and hands to a handler; the packets a client sends are handled as modern ones and are not passed here

    default void processUseEntity(legacyconnector.v1_12_2.net.minecraft.network.play.client.CPacketUseEntity packet) {
    }

    default void handleAnimation(legacyconnector.v1_12_2.net.minecraft.network.play.client.CPacketAnimation packet) {
    }

    default void processClickWindow(legacyconnector.v1_12_2.net.minecraft.network.play.client.CPacketClickWindow packet) {
    }

    default void processClientSettings(legacyconnector.v1_12_2.net.minecraft.network.play.client.CPacketClientSettings packet) {
    }

    default void processConfirmTransaction(legacyconnector.v1_12_2.net.minecraft.network.play.client.CPacketConfirmTransaction packet) {
    }
}
