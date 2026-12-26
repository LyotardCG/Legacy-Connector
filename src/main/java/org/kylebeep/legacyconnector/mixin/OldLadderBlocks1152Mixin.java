package org.kylebeep.legacyconnector.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.ScaffoldingBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.v1_15_2.migrate.OldLadders1152;
import org.spongepowered.asm.mixin.Mixin;

/** The ladders, vines and scaffolding of mods of 1.15.2 and older can be climbed without a tag. Applied only with such a mod ({@code LegacyMixinPlugin}). */
@Mixin({LadderBlock.class, VineBlock.class, ScaffoldingBlock.class})
public abstract class OldLadderBlocks1152Mixin extends Block {
    private OldLadderBlocks1152Mixin(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isLadder(BlockState state, LevelReader level, BlockPos pos, LivingEntity entity) {
        return state.is(BlockTags.CLIMBABLE) || OldLadders1152.climbable(this);
    }
}
