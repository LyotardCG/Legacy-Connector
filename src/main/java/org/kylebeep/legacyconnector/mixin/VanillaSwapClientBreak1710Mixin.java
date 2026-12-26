package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaSwap1710;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A vanilla block a 1.7.10 mod replaced in the registry ({@link VanillaSwap1710}), broken by the player on the client. */
@Mixin(MultiPlayerGameMode.class)
public abstract class VanillaSwapClientBreak1710Mixin {
    @WrapOperation(method = "destroyBlock", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;onDestroyedByPlayer(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/player/Player;ZLnet/minecraft/world/level/material/FluidState;)Z"))
    private boolean legacyconnector$swapHarvested(BlockState state, Level level, BlockPos pos, Player player, boolean harvests, FluidState fluid, Operation<Boolean> original) {
        var s = VanillaSwap1710.swapOf(state.getBlock(), state);
        if (s != null) VanillaSwap1710.harvested(s, state, level, pos, player);
        return original.call(state, level, pos, player, harvests, fluid);
    }

    @WrapOperation(method = "destroyBlock", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;destroy(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V"))
    private void legacyconnector$swapDestroyed(Block block, LevelAccessor level, BlockPos pos, BlockState state, Operation<Void> original) {
        var s = VanillaSwap1710.swapOf(block, state);
        if (s != null) VanillaSwap1710.destroyed(s, state, level, pos);
        original.call(block, level, pos, state);
    }
}
