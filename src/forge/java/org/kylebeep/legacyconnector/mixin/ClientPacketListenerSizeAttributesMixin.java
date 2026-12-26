package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundUpdateAttributesPacket;
import net.minecraft.world.entity.LivingEntity;
import org.kylebeep.legacyconnector.core.SizeAttributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** An entity takes its new size on the client when the server sends its {@link SizeAttributes}. */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerSizeAttributesMixin {
    @Inject(method = "handleUpdateAttributes", at = @At("TAIL"))
    private void legacyconnector$size(ClientboundUpdateAttributesPacket packet, CallbackInfo ci) {
        var level = Minecraft.getInstance().level;
        if (level != null && level.getEntity(packet.getEntityId()) instanceof LivingEntity living) SizeAttributes.received(living, packet.getValues());
    }
}
