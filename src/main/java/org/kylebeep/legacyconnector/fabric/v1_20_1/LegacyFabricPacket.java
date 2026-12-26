package org.kylebeep.legacyconnector.fabric.v1_20_1;

import net.minecraft.network.FriendlyByteBuf;

/** Fabric API's {@code FabricPacket} (0.77 to 1.20.4): a message that writes itself; its {@link LegacyPacketType} names the channel and reads it. */
public interface LegacyFabricPacket {
    void write(FriendlyByteBuf buf);

    LegacyPacketType<?> getType();
}
