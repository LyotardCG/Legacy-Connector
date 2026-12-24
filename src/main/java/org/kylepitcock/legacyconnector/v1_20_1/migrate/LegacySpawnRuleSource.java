package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Implemented by a mod block class that overrides Forge 40-47's {@code isValidSpawn(state, level, pos, placementType, entityType)} (1.21.1 has no such
 * block method): Forge asked it in the on-ground spawn check about the block under the mob ({@code LegacyBlockSpawnRuleMixin}).
 */
public interface LegacySpawnRuleSource {
    boolean isValidSpawn(BlockState state, BlockGetter level, BlockPos pos, SpawnPlacementType placement, EntityType<?> type);
}
