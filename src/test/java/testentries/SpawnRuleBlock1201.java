package testentries;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacySpawnRuleSource;

/** A Forge 47 block that overrides {@code isValidSpawn(state, level, pos, placementType, entityType)}, as the migration marks it. */
public class SpawnRuleBlock1201 extends Block implements LegacySpawnRuleSource {
    public SpawnRuleBlock1201() {
        super(BlockBehaviour.Properties.of().isValidSpawn((state, level, pos, type) -> false));
    }

    @Override
    public boolean isValidSpawn(BlockState state, BlockGetter level, BlockPos pos, SpawnPlacementType placement, EntityType<?> type) {
        return true;
    }
}
