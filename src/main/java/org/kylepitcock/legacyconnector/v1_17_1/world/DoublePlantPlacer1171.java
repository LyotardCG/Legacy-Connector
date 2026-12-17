package org.kylepitcock.legacyconnector.v1_17_1.world;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Random;

/** 1.17's {@code DoublePlantPlacer}: both halves of a tall plant. */
public class DoublePlantPlacer1171 extends BlockPlacer1171 {
    public static final DoublePlantPlacer1171 INSTANCE = new DoublePlantPlacer1171();

    @Override
    public void place(LevelAccessor level, BlockPos pos, BlockState state, Random random) {
        DoublePlantBlock.placeAt(level, state, pos, 2);
    }

    @Override
    String typeName() {
        return "double_plant_placer";
    }
}
