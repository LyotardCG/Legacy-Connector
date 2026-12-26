package legacyconnector.v1_12_2.net.minecraft.network.login;

import legacyconnector.v1_12_2.net.minecraft.network.INetHandler;
import legacyconnector.v1_12_2.net.minecraft.network.login.client.CPacketLoginStart;

/** The server's handler of the login packets (the modern game logs players in itself; the encryption answer has no legacy packet here). */
public interface INetHandlerLoginServer extends INetHandler {
    void processLoginStart(CPacketLoginStart packetIn);
}
