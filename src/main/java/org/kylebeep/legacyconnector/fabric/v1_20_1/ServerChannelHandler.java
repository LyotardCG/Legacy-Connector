package org.kylebeep.legacyconnector.fabric.v1_20_1;

import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

/** Fabric API's {@code ServerPlayNetworking.PlayChannelHandler} up to 1.20.4: the receiver of the raw bytes of a channel id. */
@FunctionalInterface
public interface ServerChannelHandler {
    void receive(MinecraftServer server, ServerPlayer player, ServerGamePacketListenerImpl handler, FriendlyByteBuf buf, PacketSender responseSender);
}
