package org.kylepitcock.legacyconnector.v1_17_1.world;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Random;

/** 1.17's {@code SimpleBlockPlacer}: one block. */
public class SimpleBlockPlacer1171 extends BlockPlacer1171 {
    public static final SimpleBlockPlacer1171 INSTANCE = new SimpleBlockPlacer1171();

    @Override
    public void place(LevelAccessor level, BlockPos pos, BlockState state, Random random) {
        level.setBlock(pos, state, 2);
    }

    @Override
    String typeName() {
        return "simple_block_placer";
    }
}
