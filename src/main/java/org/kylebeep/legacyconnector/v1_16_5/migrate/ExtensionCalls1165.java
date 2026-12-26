package org.kylebeep.legacyconnector.v1_16_5.migrate;

import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.HitResult;

/**
 * Forge's old block and item hooks, called through {@code IForgeBlock} or {@code IForgeItem} themselves or a mod's own interface that extends one (CoFH's
 * dismantling asks {@code this.getPickBlock}, a block calls {@code IForgeBlock.super.removedByPlayer}). The receiver is typed as that interface, so it is an
 * {@code Object} here; only blocks and items implement them. What they answer is what the rows of {@code Block} and {@code Item} answer.
 */
public final class ExtensionCalls1165 {
    private ExtensionCalls1165() {}

    public static ItemStack getPickBlock(Object block, BlockState state, HitResult hit, BlockGetter level, BlockPos pos, Player player) {
        return Misc1165.getPickBlock((Block) block, state, hit, level, pos, player);
    }

    public static ItemStack getPickBlockDefault(Object block, BlockState state, HitResult hit, BlockGetter level, BlockPos pos, Player player) {
        return Misc1165.getPickBlockDefault((Block) block, state, hit, level, pos, player);
    }

    public static boolean removedByPlayer(Object block, BlockState state, Level level, BlockPos pos, Player player, boolean willHarvest, FluidState fluid) {
        return Misc1165.removedByPlayer((Block) block, state, level, pos, player, willHarvest, fluid);
    }

    public static boolean removedByPlayerDefault(Object block, BlockState state, Level level, BlockPos pos, Player player, boolean willHarvest, FluidState fluid) {
        return Misc1165.removedByPlayerDefault((Block) block, state, level, pos, player, willHarvest, fluid);
    }

    public static Set<ToolType1165> getToolTypes(Object item, ItemStack stack) {
        return Harvest1165.getToolTypes((Item) item, stack);
    }
}
