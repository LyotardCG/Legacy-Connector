package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.pathfinder.PathType;

/**
 * Implemented by a mod's walk node evaluator that overrides 1.20.1's {@code WalkNodeEvaluator.evaluateBlockPathType(BlockGetter, BlockPos, PathType)}
 * (forward/1.20.1/mc-bridges.tsv): the type of each block in the mob's box, adjusted with a look at where the mob stands. 1.21.1 adjusts inline in
 * {@code getPathTypeWithinMobBB}; WalkNodeEvaluatorLegacyEvaluate1201Mixin calls the override there.
 */
public interface LegacyBlockPathEvaluator {
    PathType evaluateBlockPathType(BlockGetter level, BlockPos mobPos, PathType type);
}
