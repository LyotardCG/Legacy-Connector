package legacyconnector.v1_12_2.net.minecraft.network.login;

import legacyconnector.v1_12_2.net.minecraft.network.INetHandler;
import legacyconnector.v1_12_2.net.minecraft.network.login.server.SPacketDisconnect;
import legacyconnector.v1_12_2.net.minecraft.network.login.server.SPacketEnableCompression;
import legacyconnector.v1_12_2.net.minecraft.network.login.server.SPacketLoginSuccess;

/** The client end of a connection that logs in: the modern client does this itself. */
public interface INetHandlerLoginClient extends INetHandler {
    default void handleLoginSuccess(SPacketLoginSuccess packetIn) {
    }

    default void handleDisconnect(SPacketDisconnect packetIn) {
    }

    default void handleEnableCompression(SPacketEnableCompression packetIn) {
    }
}
