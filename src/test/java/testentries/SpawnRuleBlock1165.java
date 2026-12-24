package testentries;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.kylepitcock.legacyconnector.v1_16_5.migrate.Hooks1165;

/**
 * A Forge 36 block that overrides {@code canCreatureSpawn(state, world, pos, placementType, entityType)}, as the migration leaves it: marked with
 * {@link Hooks1165.CreatureSpawn}. Its plain spawn predicate refuses every mob, its override lets them spawn.
 */
public class SpawnRuleBlock1165 extends Block implements Hooks1165.CreatureSpawn {
    public SpawnPlacementType asked;

    public SpawnRuleBlock1165() {
        super(BlockBehaviour.Properties.of().isValidSpawn((state, level, pos, type) -> false));
    }

    @Override
    public boolean canCreatureSpawn(BlockState state, BlockGetter level, BlockPos pos, SpawnPlacementType placement, EntityType<?> type) {
        asked = placement;
        return true;
    }
}
