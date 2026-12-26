package legacyconnector.v1_7_10.codechicken.lib.packet;

/** A tile entity whose description packet is a {@link PacketCustom}. */
public interface ICustomPacketTile {
    void handleDescriptionPacket(PacketCustom packet);
}
