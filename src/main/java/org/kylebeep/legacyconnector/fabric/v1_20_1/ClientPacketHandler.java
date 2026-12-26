package org.kylebeep.legacyconnector.fabric.v1_20_1;

import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.minecraft.client.player.LocalPlayer;

/** Fabric API's {@code ClientPlayNetworking.PlayPacketHandler} (0.77 to 1.20.4). */
@FunctionalInterface
public interface ClientPacketHandler<T extends LegacyFabricPacket> {
    void receive(T packet, LocalPlayer player, PacketSender responseSender);
}
