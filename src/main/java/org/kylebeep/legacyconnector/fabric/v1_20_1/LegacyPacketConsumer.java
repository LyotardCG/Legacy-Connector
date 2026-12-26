package org.kylebeep.legacyconnector.fabric.v1_20_1;

import net.minecraft.network.FriendlyByteBuf;

/** Fabric API's {@code PacketConsumer} of networking v0: a receiver of a channel's messages. */
@FunctionalInterface
public interface LegacyPacketConsumer {
    void accept(LegacyPacketContext context, FriendlyByteBuf buffer);
}
