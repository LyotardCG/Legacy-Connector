package legacyconnector.v1_6_4.facade.codechicken.lib.packet;

/** Facade of the 1.7.10 shim's {@code PacketCustom} for 1.6.4 mods. See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class PacketCustom {
    private PacketCustom() {}

    public static void assignHandler(String channel, int firstID, int lastID, legacyconnector.v1_7_10.codechicken.lib.packet.PacketCustom.ICustomPacketHandler handler) {
        legacyconnector.v1_7_10.codechicken.lib.packet.PacketCustom.assignHandler((Object) channel, firstID, lastID, handler);
    }

    /** 1.7.10's {@code compress}. */
    public static legacyconnector.v1_7_10.codechicken.lib.packet.PacketCustom compressed(legacyconnector.v1_7_10.codechicken.lib.packet.PacketCustom self) {
        return self.compress();
    }

    /** The flag made the game send the packet with the chunks; it has no such queue any more, and packets keep their order. */
    public static legacyconnector.v1_7_10.codechicken.lib.packet.PacketCustom setChunkDataPacket(legacyconnector.v1_7_10.codechicken.lib.packet.PacketCustom self) {
        return self;
    }
}
