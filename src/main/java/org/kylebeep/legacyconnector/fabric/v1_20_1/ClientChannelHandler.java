package org.kylebeep.legacyconnector.fabric.v1_20_1;

import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.FriendlyByteBuf;

/** Fabric API's {@code ClientPlayNetworking.PlayChannelHandler} up to 1.20.4: the receiver of the raw bytes of a channel id. */
@FunctionalInterface
public interface ClientChannelHandler {
    void receive(Minecraft client, ClientPacketListener handler, FriendlyByteBuf buf, PacketSender responseSender);
}
