package org.kylebeep.legacyconnector.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.v1_7_10.bridge.SwapTarget1710;
import org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaSwap1710;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Holds the {@link VanillaSwap1710} of a vanilla block a 1.7.10 mod's object replaced in the registry, and lets that object drop itself its own way. */
@Mixin(Block.class)
public abstract class VanillaSwapBlock1710Mixin implements SwapTarget1710 {
    @Unique
    private volatile VanillaSwap1710.BlockSwap[] legacyconnector$swaps1710;

    @Override
    public VanillaSwap1710.BlockSwap[] legacyconnector$swaps1710() {
        return legacyconnector$swaps1710;
    }

    @Override
    public void legacyconnector$setSwaps1710(VanillaSwap1710.BlockSwap[] swaps) {
        legacyconnector$swaps1710 = swaps;
    }

    @Inject(method = "dropResources(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V",
            at = @At("HEAD"), cancellable = true)
    private static void legacyconnector$swapDrop(BlockState state, Level level, BlockPos pos, CallbackInfo ci) {
        if (VanillaSwap1710.dropped(state, level, pos)) ci.cancel();
    }

    @Inject(method = "dropResources(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;)V",
            at = @At("HEAD"), cancellable = true)
    private static void legacyconnector$swapDrop(BlockState state, LevelAccessor level, BlockPos pos, BlockEntity tile, CallbackInfo ci) {
        if (VanillaSwap1710.dropped(state, level, pos)) ci.cancel();
    }

    @Inject(method = "dropResources(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)V",
            at = @At("HEAD"), cancellable = true)
    private static void legacyconnector$swapDrop(BlockState state, Level level, BlockPos pos, BlockEntity tile, Entity breaker, ItemStack tool, CallbackInfo ci) {
        if (VanillaSwap1710.dropped(state, level, pos)) ci.cancel();
    }
}
