package legacyconnector.v1_6_4.codechicken.lib.packet;

import legacyconnector.v1_6_4.cpw.mods.fml.common.network.ITinyPacketHandler;
import legacyconnector.v1_6_4.net.minecraft.network.packet.Packet131MapData;
import legacyconnector.v1_7_10.net.minecraft.network.INetHandler;

/** Named in a mod's {@code @NetworkMod}. The library sent its packets as tiny packets then; here they have a channel of the mod's, so none arrives. */
public final class PacketCustom$CustomTinyPacketHandler implements ITinyPacketHandler {
    @Override
    public void handle(INetHandler handler, Packet131MapData mapData) {}
}
