package org.kylebeep.legacyconnector.v1_20_1.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Forge's {@code IForgeItem.onBlockStartBreak(stack, pos, player)} (1.13.2 to 1.20.1): the item in the main hand was asked before a player's block broke, on
 * the server after the break event and on the client first of all; true left the block alone. Mods break the other blocks of an area tool, a vein or a tree
 * there, or do the whole break themselves. NeoForge has no such method. The loader puts {@link Asked} on every item class that declares it.
 */
public final class StartBreak1201 {
    /** An item class of a translated mod with its own {@code onBlockStartBreak}. */
    public interface Asked {
        boolean onBlockStartBreak(ItemStack stack, BlockPos pos, Player player);
    }

    private StartBreak1201() {}

    /** Whether the item in the player's main hand keeps the block at {@code pos} from breaking. */
    public static boolean cancels(Player player, BlockPos pos) {
        return stack(player.getMainHandItem(), pos, player);
    }

    /** {@code stack.onBlockStartBreak(pos, player)}: Forge did not ask the item of an empty stack. */
    public static boolean stack(ItemStack stack, BlockPos pos, Player player) {
        return !stack.isEmpty() && item(stack.getItem(), stack, pos, player);
    }

    /** {@code item.onBlockStartBreak(stack, pos, player)}. */
    public static boolean item(Item item, ItemStack stack, BlockPos pos, Player player) {
        return asked(item, stack, pos, player);
    }

    static boolean asked(Object item, ItemStack stack, BlockPos pos, Player player) {
        return item instanceof Asked own && own.onBlockStartBreak(stack, pos, player);
    }

    /** {@code super.onBlockStartBreak(...)}: Forge's default, the break goes on. */
    public static boolean goesOn(Item item, ItemStack stack, BlockPos pos, Player player) {
        return false;
    }
}
