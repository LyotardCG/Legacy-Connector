package org.kylebeep.legacyconnector.v1_18_2.migrate;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ItemAbility;

/**
 * Forge 37-40's block tool modification {@code getToolModifiedState(state, level, pos, player, stack, toolAction)} (strip, scrape, wax off, flatten, till,
 * douse; gone in Forge 41), on NeoForge's {@code getToolModifiedState(state, context, ability, simulate)}. A block class that overrides the old method
 * answers the new one through it (mc-bridges {@code self:} row, {@link Modified}); a call of the old method asks the new one; a super call gets the game's
 * own answer for the block without the legacy override, which is what Forge's default of the old method gave.
 */
public final class Tools1182 {
    private Tools1182() {}

    /** The old method of a block class that overrides it (the bridge adds this interface to the class). */
    public interface Modified {
        BlockState getToolModifiedState(BlockState state, Level level, BlockPos pos, Player player, ItemStack stack, ItemAbility ability);
    }

    /**
     * NeoForge's question of a block class with a Forge 40 override: the override answers with the context's parts. The old method had no simulate flag;
     * a simulated question is asked as a real one (the answer is the state either way). The ability is typed Object: the generated bridge passes a type
     * of NeoForge as Object.
     */
    public static BlockState toolModifiedByOverride(Object self, BlockState state, UseOnContext context, Object ability, boolean simulate) {
        return ((Modified) self).getToolModifiedState(state, context.getLevel(), context.getClickedPos(), context.getPlayer(), context.getItemInHand(),
                (ItemAbility) ability);
    }

    /** {@code block.getToolModifiedState(state, level, pos, player, stack, action)} called on a block: NeoForge's question, which reaches an override. */
    public static BlockState blockToolModifiedState(Block block, BlockState state, Level level, BlockPos pos, Player player, ItemStack stack,
                                                    ItemAbility ability) {
        return block.getToolModifiedState(state, context(level, pos, player, stack), ability, false);
    }

    /**
     * A legacy override's super call of the old method: NeoForge's answer of the class above the block's topmost legacy override (Forge's default
     * strips, scrapes, waxes off, flattens and tills like NeoForge's does); a block without one is asked directly.
     */
    public static BlockState baseToolModifiedState(Block block, BlockState state, Level level, BlockPos pos, Player player, ItemStack stack,
                                                   ItemAbility ability) {
        UseOnContext context = context(level, pos, player, stack);
        MethodHandle above = ABOVE.get(block.getClass());
        if (above == null) return block.getToolModifiedState(state, context, ability, false);
        try {
            return (BlockState) above.invoke(block, state, context, ability, false);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
    }

    private static final ClassValue<MethodHandle> ABOVE = new ClassValue<>() {
        @Override
        protected MethodHandle computeValue(Class<?> type) {
            return org.kylebeep.legacyconnector.v1_16_5.migrate.Hooks1165.aboveOverrides(type, "getToolModifiedState",
                    MethodType.methodType(BlockState.class, BlockState.class, UseOnContext.class, ItemAbility.class, boolean.class), Modified.class);
        }
    };

    /** The context Forge built for the old method's callers: the block's top face at its centre, held in the main hand. */
    static UseOnContext context(Level level, BlockPos pos, Player player, ItemStack stack) {
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        return new UseOnContext(level, player, InteractionHand.MAIN_HAND, stack, hit);
    }

    /** {@code IForgeBlock.super.getToolModifiedState(...)} of a mixin or block that names the interface: the same answer as the block's super call. */
    public static BlockState baseToolModifiedState(net.neoforged.neoforge.common.extensions.IBlockExtension block, BlockState state, Level level, BlockPos pos,
                                                   Player player, ItemStack stack, ItemAbility ability) {
        return baseToolModifiedState((Block) block, state, level, pos, player, stack, ability);
    }

    /** The old method called through the interface. */
    public static BlockState blockToolModifiedState(net.neoforged.neoforge.common.extensions.IBlockExtension block, BlockState state, Level level, BlockPos pos,
                                                    Player player, ItemStack stack, ItemAbility ability) {
        return blockToolModifiedState((Block) block, state, level, pos, player, stack, ability);
    }
}
