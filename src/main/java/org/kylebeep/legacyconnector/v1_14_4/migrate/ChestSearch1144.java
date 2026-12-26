package org.kylebeep.legacyconnector.v1_14_4.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;

/**
 * 1.14's {@code ChestBlock$ChestSearchCallback} (MCP {@code InventoryFactory}): what a chest's search for its other half answers for one chest and for two.
 * 1.15 replaced it by {@code DoubleBlockCombiner}.
 */
public interface ChestSearch1144<T> {
    T acceptDouble(ChestBlockEntity first, ChestBlockEntity second);

    T acceptSingle(ChestBlockEntity chest);
}
