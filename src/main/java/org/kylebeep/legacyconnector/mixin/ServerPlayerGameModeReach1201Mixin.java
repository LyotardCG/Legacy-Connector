package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import org.kylebeep.legacyconnector.v1_20_1.migrate.ForgeReach1201;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Whether a player may dig a block there: Forge's patch asked {@code player.canReach} ({@link ForgeReach1201}). */
@Mixin(ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModeReach1201Mixin {
    @Shadow
    @Final
    protected ServerPlayer player;

    @ModifyExpressionValue(method = "handleBlockBreakAction", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayer;canInteractWithBlock(Lnet/minecraft/core/BlockPos;D)Z"))
    private boolean legacyconnector$blockInReach(boolean near, @Local(argsOnly = true) BlockPos pos) {
        return ForgeReach1201.blockInReach(player, pos, near);
    }
}
