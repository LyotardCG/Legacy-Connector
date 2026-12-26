package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BubbleColumnBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 1.16's {@code BubbleColumnBlock.getDrag(level, pos)}: which way the block under a column pulls. 1.17 reads the column's state off that block and makes it
 * plain water for a block it does not know, so a mod's own column source (its hooks in {@code canSurvive} and {@code getDrag}) lost its column at the next
 * tick. The old method is put back with its old body and locals ({@code E} row of {@code mixin-targets.tsv}) and asked only where {@code canSurvive} keeps a
 * column that 1.21.1 would turn into water; without such a hook that never happens. Applied before mods' mixins.
 */
@Mixin(value = BubbleColumnBlock.class, priority = 100)
public abstract class BubbleColumnDragLegacy1165Mixin {
    private static boolean getDrag(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.is(Blocks.BUBBLE_COLUMN)) return state.getValue(BubbleColumnBlock.DRAG_DOWN);
        return !state.is(Blocks.SOUL_SAND);
    }

    @ModifyExpressionValue(method = "updateColumn(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockState;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/BubbleColumnBlock;getColumnState(Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private static BlockState legacyconnector$modColumn1165(BlockState column, @Local(argsOnly = true) LevelAccessor level, @Local(argsOnly = true) BlockPos pos) {
        if (column.is(Blocks.BUBBLE_COLUMN)) return column;
        BlockState kept = Blocks.BUBBLE_COLUMN.defaultBlockState();
        return kept.canSurvive(level, pos) ? kept.setValue(BubbleColumnBlock.DRAG_DOWN, getDrag(level, pos.below())) : column;
    }
}
