package legacyconnector.v1_6_4.codechicken.lib.packet;

import legacyconnector.v1_7_10.codechicken.lib.packet.PacketCustom;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayerMP;
import legacyconnector.v1_7_10.net.minecraft.network.NetHandlerPlayServer;
import legacyconnector.v1_7_10.net.minecraft.network.play.INetHandlerPlayServer;

/** The 1.6.4 library's handler: the connection comes before the player. */
public interface PacketCustom$IServerPacketHandler extends PacketCustom.IServerPacketHandler {
    void handlePacket(PacketCustom packet, NetHandlerPlayServer handler, EntityPlayerMP sender);

    @Override
    default void handlePacket(PacketCustom packet, EntityPlayerMP sender, INetHandlerPlayServer handler) {
        handlePacket(packet, handler instanceof NetHandlerPlayServer h ? h : null, sender);
    }
}
