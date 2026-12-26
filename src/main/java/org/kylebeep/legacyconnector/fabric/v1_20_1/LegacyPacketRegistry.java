package org.kylebeep.legacyconnector.fabric.v1_20_1;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.resources.ResourceLocation;

/** Fabric API's {@code PacketRegistry} of networking v0 (deprecated since 1.16, gone in 1.21): a front of the play networking by channel id. */
public interface LegacyPacketRegistry {
    Packet<?> toPacket(ResourceLocation id, FriendlyByteBuf buf);

    void register(ResourceLocation id, LegacyPacketConsumer consumer);

    void unregister(ResourceLocation id);
}
