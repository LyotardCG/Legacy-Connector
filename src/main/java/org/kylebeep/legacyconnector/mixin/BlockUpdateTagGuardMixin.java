package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.kylebeep.legacyconnector.core.ChunkTagGuard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The same block entity right after it was placed: its update packet is left out when the mod fails to build it ({@link ChunkTagGuard}). */
@Mixin(ChunkHolder.class)
public abstract class BlockUpdateTagGuardMixin {
    @WrapOperation(method = "broadcastBlockEntity", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/entity/BlockEntity;getUpdatePacket()Lnet/minecraft/network/protocol/Packet;"))
    private Packet<?> legacyconnector$guardPacket(BlockEntity be, Operation<Packet<?>> original) {
        return ChunkTagGuard.orElse(be, () -> original.call(be), null);
    }
}
