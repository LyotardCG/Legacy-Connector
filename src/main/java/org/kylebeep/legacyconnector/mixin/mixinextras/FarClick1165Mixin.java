package org.kylebeep.legacyconnector.mixin.mixinextras;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.kylebeep.legacyconnector.core.FarClicks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** A click on the part of a 1.13 to 1.17.1 mod's block shape that leaves the block's cell is taken, as those versions' servers did ({@link FarClicks}). */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class FarClick1165Mixin {
    @Shadow
    public ServerPlayer player;

    @ModifyExpressionValue(method = "handleUseItemOn", at = @At(value = "CONSTANT", args = "doubleValue=1.0000001"), require = 0)
    private double legacyconnector$farClick(double limit, @Local(argsOnly = true) ServerboundUseItemOnPacket packet) {
        return FarClicks.limit(limit, player, packet.getHitResult());
    }

    @WrapOperation(method = "handleUseItemOn", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayer;canInteractWithBlock(Lnet/minecraft/core/BlockPos;D)Z"), require = 0)
    private boolean legacyconnector$farReach(ServerPlayer self, BlockPos pos, double extra, Operation<Boolean> original,
            @Local(argsOnly = true) ServerboundUseItemOnPacket packet) {
        return original.call(self, pos, extra) || FarClicks.reaches(self, pos, packet.getHitResult());
    }
}
