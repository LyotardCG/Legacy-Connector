package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import org.kylepitcock.legacyconnector.v1_20_1.client.ClientSpawn1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The add packet of an entity type with a Forge custom client factory is held, on the game thread, until its extra spawn data arrives
 * ({@code ClientSpawn1201}); every other add packet is vanilla's as before. The data comes as the next packet of the entity's bundle; any other packet
 * of the bundle (the entity's synced data, equipment, attributes), and the bundle's end, first spawns what is still held: that entity has no extra data.
 */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerClientFactory1201Mixin {
    @Inject(method = "handleAddEntity", cancellable = true, at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/util/thread/BlockableEventLoop;)V"))
    private void lc$customClientFactory(ClientboundAddEntityPacket packet, CallbackInfo ci) {
        if (ClientSpawn1201.hold(packet)) ci.cancel();
    }

    @WrapOperation(method = "handleBundlePacket", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/protocol/Packet;handle(Lnet/minecraft/network/PacketListener;)V"))
    private void lc$customClientFactoryBundled(Packet<?> packet, PacketListener listener, Operation<Void> original) {
        ClientSpawn1201.beforeBundled(packet);
        original.call(packet, listener);
    }

    @Inject(method = "handleBundlePacket", at = @At("RETURN"))
    private void lc$customClientFactoryBundleEnd(CallbackInfo ci) {
        ClientSpawn1201.flush();
    }
}
