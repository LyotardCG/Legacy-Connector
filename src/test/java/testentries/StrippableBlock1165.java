package testentries;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.ItemAbility;
import org.kylepitcock.legacyconnector.v1_16_5.migrate.Harvest1165;
import org.kylepitcock.legacyconnector.v1_16_5.migrate.Hooks1165;
import org.kylepitcock.legacyconnector.v1_16_5.migrate.ToolType1165;

/**
 * A Forge 36 block that overrides {@code getToolModifiedState(state, world, pos, player, stack, toolType)}, as the migration leaves it (outside the layer's
 * packages): marked with {@link Hooks1165.ToolModified}, its NeoForge method answered by {@link Harvest1165#toolModifiedByOverride}.
 */
public class StrippableBlock1165 extends Block implements Hooks1165.ToolModified {
    public ToolType1165 asked;

    public StrippableBlock1165() {
        super(BlockBehaviour.Properties.of());
    }

    @Override
    public BlockState getToolModifiedState(BlockState state, Level level, BlockPos pos, Player player, ItemStack stack, ToolType1165 toolType) {
        asked = toolType;
        return Blocks.DIAMOND_BLOCK.defaultBlockState();
    }

    @Override
    public BlockState getToolModifiedState(BlockState state, UseOnContext context, ItemAbility ability, boolean simulate) {
        return Harvest1165.toolModifiedByOverride(this, state, context, ability, simulate);
    }
}
