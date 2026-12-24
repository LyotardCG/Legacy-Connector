package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.PathContext1201;
import org.spongepowered.asm.mixin.Mixin;

/** The level and position of the pathfinder's path type check, for 1.16 to 1.20 {@code isPathfindable(state, level, pos, type)} overrides ({@link PathContext1201}). */
@Mixin(WalkNodeEvaluator.class)
public abstract class PathfindingContextMixin {
    @WrapMethod(method = "getPathTypeFromState")
    private static PathType legacyconnector$pathContext(BlockGetter level, BlockPos pos, Operation<PathType> original) {
        PathContext1201.Frame frame = PathContext1201.frame();
        BlockGetter oldLevel = PathContext1201.swapLevel(frame, level);
        BlockPos oldPos = PathContext1201.swapPos(frame, pos);
        try {
            return original.call(level, pos);
        } finally {
            PathContext1201.swapLevel(frame, oldLevel);
            PathContext1201.swapPos(frame, oldPos);
        }
    }
}
