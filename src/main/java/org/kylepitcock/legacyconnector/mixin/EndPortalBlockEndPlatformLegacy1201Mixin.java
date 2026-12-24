package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.EndPortalBlock;
import org.kylepitcock.legacyconnector.v1_20_1.LegacyQueries1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A player going to the End gets the obsidian platform through 1.20.1's {@code ServerPlayer.createEndPlatform} ({@code ServerPlayerEndPlatformLegacy1201Mixin}),
 * at the spawn point 1.20.1 passed (one above the platform); other entities, and a player when that method is absent or fails, get 1.21.1's platform.
 */
@Mixin(value = EndPortalBlock.class, priority = 100)
public abstract class EndPortalBlockEndPlatformLegacy1201Mixin {
    @WrapOperation(method = "getPortalDestination", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/feature/EndPlatformFeature;createEndPlatform(Lnet/minecraft/world/level/ServerLevelAccessor;Lnet/minecraft/core/BlockPos;Z)V"),
            require = 0)
    private void legacyconnector$playerEndPlatform(ServerLevelAccessor level, BlockPos pos, boolean dropBlocks, Operation<Void> original,
            @Local(argsOnly = true) Entity entity) {
        if (entity instanceof ServerPlayer player && level instanceof ServerLevel serverLevel
                && LegacyQueries1201.endPlatform(player, serverLevel, pos.above())) return;
        original.call(level, pos, dropBlocks);
    }
}
