package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.16.5's {@code handleBlockEntityData(packet)} read the position, looked the block entity up (it may be null) and then asked the packet for its type;
 * legacy injections at that call capture the two locals. 1.21.1 looks the block entity up by type and works in a lambda. The old steps stand in
 * {@link #lc$blockEntityData}, run where 1.21.1 reads the position ({@code E} and {@code S} rows). Applied before mods' mixins (priority).
 */
@Mixin(value = ClientPacketListener.class, priority = 100)
public abstract class ClientPacketListenerBlockEntityDataLegacy1165Mixin {
    @Shadow
    private ClientLevel level;

    @Inject(method = "handleBlockEntityData", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/protocol/game/ClientboundBlockEntityDataPacket;getPos()Lnet/minecraft/core/BlockPos;"), require = 0)
    private void legacyconnector$oldOrder(ClientboundBlockEntityDataPacket packet, CallbackInfo ci) {
        if (this.level != null) lc$blockEntityData(packet);
    }

    /** The first steps of the 1.16.5 method; the type is stored as it was there (an injection after the assignment). */
    public void lc$blockEntityData(ClientboundBlockEntityDataPacket packet) {
        BlockPos pos = packet.getPos();
        BlockEntity blockEntity = this.level.getBlockEntity(pos);
        BlockEntityType<?> type = packet.getType();
        if (type == null) return;
    }
}
