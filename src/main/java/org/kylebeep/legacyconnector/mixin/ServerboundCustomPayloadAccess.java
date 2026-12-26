package org.kylebeep.legacyconnector.mixin;

import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Forge 36 built custom payload packets empty and then named and filled them ({@code new SCustomPayloadPlayPacket()}, {@code ICustomPacket.setName},
 * {@code setData}; Forge's own {@code NetworkDirection.buildPacket} did so). 1.21.1's packet is a record of its payload, so the setters
 * ({@code FacadeCompat}) replace the payload through this accessor.
 */
@Mixin(ServerboundCustomPayloadPacket.class)
public interface ServerboundCustomPayloadAccess {
    @Mutable @Accessor("payload") void legacyconnector$setPayload(CustomPacketPayload payload);
}
