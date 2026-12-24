package testentries;

import net.minecraft.core.BlockPos;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A legacy mod's ore (a game ore subclass) whose own experience override, as the migration bridges it, answers NeoForge's {@code getExpDrop}: its
 * super call must reach the ore's answer, never this override again.
 */
public class XpOre1201 extends DropExperienceBlock {
    public XpOre1201() {
        super(ConstantInt.of(5), BlockBehaviour.Properties.of());
    }

    @Override
    public int getExpDrop(BlockState state, LevelAccessor level, BlockPos pos, BlockEntity blockEntity, Entity breaker, ItemStack tool) {
        return 99;
    }
}
