package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.portal.PortalForcer;
import org.kylepitcock.legacyconnector.v1_20_1.LegacyQueries1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 1.20.1 asked {@code ServerPlayer.getExitPortal(level, exitPos, isNether, border)} for the portal a player arrives at; 1.21.1's
 * {@code NetherPortalBlock.getExitPortal} searches with {@code PortalForcer.findClosestPortalPosition}. For a player, the put-back method
 * ({@code ServerPlayerExitPortalLegacy1201Mixin}, where 1.20.1 mods' injections answer, such as a remembered return portal) is asked first; a portal it
 * answers is used when it still stands (its corner is a portal block), else the search runs as before.
 */
@Mixin(value = NetherPortalBlock.class, priority = 100)
public abstract class NetherPortalBlockExitPortalLegacy1201Mixin {
    @WrapOperation(method = "getExitPortal", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/portal/PortalForcer;findClosestPortalPosition(Lnet/minecraft/core/BlockPos;ZLnet/minecraft/world/level/border/WorldBorder;)Ljava/util/Optional;"),
            require = 0)
    private Optional<BlockPos> legacyconnector$legacyExitPortal(PortalForcer forcer, BlockPos exitPos, boolean isNether, WorldBorder border,
            Operation<Optional<BlockPos>> original, @Local(argsOnly = true) ServerLevel level, @Local(argsOnly = true) Entity entity) {
        if (entity instanceof ServerPlayer player) {
            BlockPos corner = LegacyQueries1201.exitPortal(player, level, exitPos, isNether, border);
            if (corner != null && level.getBlockState(corner).hasProperty(BlockStateProperties.HORIZONTAL_AXIS)) return Optional.of(corner);
        }
        return original.call(forcer, exitPos, isNether, border);
    }
}
