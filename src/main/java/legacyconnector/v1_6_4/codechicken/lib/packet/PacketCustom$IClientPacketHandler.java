package legacyconnector.v1_6_4.codechicken.lib.packet;

import legacyconnector.v1_7_10.codechicken.lib.packet.PacketCustom;
import legacyconnector.v1_7_10.net.minecraft.client.Minecraft;
import legacyconnector.v1_7_10.net.minecraft.client.network.NetHandlerPlayClient;
import legacyconnector.v1_7_10.net.minecraft.network.play.INetHandlerPlayClient;

/** The 1.6.4 library's handler: the connection comes before the game. */
public interface PacketCustom$IClientPacketHandler extends PacketCustom.IClientPacketHandler {
    void handlePacket(PacketCustom packet, NetHandlerPlayClient handler, Minecraft mc);

    @Override
    default void handlePacket(PacketCustom packet, Minecraft mc, INetHandlerPlayClient handler) {
        handlePacket(packet, handler instanceof NetHandlerPlayClient h ? h : null, mc);
    }
}
