package org.kylebeep.legacyconnector.v1_19_2.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.pathfinder.PathType;

/**
 * Implemented by a mod's walk node evaluator that overrides {@code WalkNodeEvaluator.evaluateBlockPathType(level, canOpenDoors, canEnterDoors, mobPos,
 * type)} of 1.16 to 1.19.2 (forward/1.19.2/mc-bridges.tsv): the type of each block in the mob's box. The flags were the evaluator's own
 * {@code canOpenDoors} and {@code canPassDoors}. WalkNodeEvaluatorLegacyEvaluate1201Mixin asks it, as it does 1.20.1's three-argument form.
 */
public interface LegacyBlockPathEvaluator1192 {
    PathType evaluateBlockPathType(BlockGetter level, boolean canOpenDoors, boolean canEnterDoors, BlockPos mobPos, PathType type);
}
