package org.kylebeep.legacyconnector.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import org.kylebeep.legacyconnector.v1_20_1.migrate.StartBreak1201;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 1.13.2 to 1.20.1: Forge asked the held item's {@code onBlockStartBreak} here, after the break event and the check for operator blocks and before the one for
 * the game mode ({@link StartBreak1201}).
 */
@Mixin(ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModeStartBreak1201Mixin {
    @Shadow
    @Final
    protected ServerPlayer player;

    @Inject(method = "destroyBlock", cancellable = true, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayer;blockActionRestricted(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/GameType;)Z"))
    private void legacyconnector$startBreak(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (StartBreak1201.cancels(player, pos)) cir.setReturnValue(false);
    }
}
