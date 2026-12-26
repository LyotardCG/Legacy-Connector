package org.kylebeep.legacyconnector.fabric.v1_20_1;

import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.minecraft.server.level.ServerPlayer;

/** Fabric API's {@code ServerPlayNetworking.PlayPacketHandler} (0.77 to 1.20.4). */
@FunctionalInterface
public interface ServerPacketHandler<T extends LegacyFabricPacket> {
    void receive(T packet, ServerPlayer player, PacketSender responseSender);
}
