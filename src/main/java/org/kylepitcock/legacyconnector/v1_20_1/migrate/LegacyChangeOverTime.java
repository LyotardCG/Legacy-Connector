package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Implemented by a mod block class that overrides 1.20.1's {@code ChangeOverTimeBlock.applyChangeOverTime} (forward/1.20.1/mc-bridges.tsv): the step
 * 1.20.1's {@code onRandomTick} took after its chance roll. 1.21.1 merged both into {@code changeOverTime} ({@link OverrideBridges1201#changeOverTime}).
 */
public interface LegacyChangeOverTime {
    void applyChangeOverTime(BlockState state, ServerLevel level, BlockPos pos, RandomSource random);
}
