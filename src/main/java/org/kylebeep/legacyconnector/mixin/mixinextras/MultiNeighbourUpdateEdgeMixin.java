package org.kylebeep.legacyconnector.mixin.mixinextras;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.core.NeighbourUpdates;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** A legacy write's update of a block in a chunk that is not loaded waits for the chunk, not the server for it ({@link NeighbourUpdates}); air takes no update. */
@Mixin(targets = "net.minecraft.world.level.redstone.CollectingNeighborUpdater$MultiNeighborUpdate")
public abstract class MultiNeighbourUpdateEdgeMixin {
    @Shadow
    @Final
    private Block sourceBlock;

    @WrapOperation(method = "runNext", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"), require = 0)
    private BlockState legacyconnector$notYetLoaded(Level level, BlockPos pos, Operation<BlockState> original) {
        return NeighbourUpdates.putOff(level, pos, sourceBlock.defaultBlockState()) ? Blocks.AIR.defaultBlockState() : original.call(level, pos);
    }
}
