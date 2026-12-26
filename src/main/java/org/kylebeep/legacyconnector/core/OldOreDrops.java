package org.kylebeep.legacyconnector.core;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.function.UnaryOperator;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Iron and gold ore dropped themselves until 1.17 made them drop raw metal. A legacy mod that looks through a block's drops (a pickaxe that turns some
 * of them into clusters, #721) compares them with the ore block, so it is shown that; a drop it leaves alone stays the raw metal in the world.
 */
public final class OldOreDrops {
    private OldOreDrops() {}

    /**
     * The drop of {@code broken} as versions before 1.17 had it, or null when that is no different. A deepslate ore dropped itself too: legacy code reads it
     * as the ore it knows, and a machine that keeps the drop (IC2's miner, #328) does not turn it into the stone one.
     */
    public static ItemStack asBefore(BlockState broken, ItemStack drop) {
        boolean itself = drop.is(Items.RAW_IRON) && (broken.is(Blocks.IRON_ORE) || broken.is(Blocks.DEEPSLATE_IRON_ORE))
                || drop.is(Items.RAW_GOLD) && (broken.is(Blocks.GOLD_ORE) || broken.is(Blocks.DEEPSLATE_GOLD_ORE));
        return itself ? new ItemStack(broken.getBlock(), drop.getCount()) : null;
    }

    /** Whether this is an iron or gold ore of the game: the blocks that dropped themselves before 1.17. */
    public static boolean droppedItself(net.minecraft.world.level.block.Block block) {
        return block == Blocks.IRON_ORE || block == Blocks.DEEPSLATE_IRON_ORE || block == Blocks.GOLD_ORE || block == Blocks.DEEPSLATE_GOLD_ORE;
    }

    /** What goes into the world for a stack {@link #asBefore} made: the raw metal while it still is that ore, else the stack as the mod left it. */
    public static ItemStack asNow(ItemStack shown) {
        if (shown.is(Items.IRON_ORE) || shown.is(Items.DEEPSLATE_IRON_ORE)) return new ItemStack(Items.RAW_IRON, shown.getCount());
        if (shown.is(Items.GOLD_ORE) || shown.is(Items.DEEPSLATE_GOLD_ORE)) return new ItemStack(Items.RAW_GOLD, shown.getCount());
        return shown;
    }

    /**
     * Runs a drop handler of a mod of 1.13.2 to 1.16.5 over the drops of {@code broken}: raw iron and gold are shown to it as the ore itself, and what is
     * still that ore afterwards is raw metal again. Those mods ask whether an ore dropped itself ({@code block.asItem() == stack.getItem()}) before they
     * multiply or replace the drop, so a deepslate ore is shown as deepslate ore. With no raw metal among the drops the handler gets the list as it is.
     */
    public static ObjectArrayList<ItemStack> through(BlockState broken, ObjectArrayList<ItemStack> drops, UnaryOperator<ObjectArrayList<ItemStack>> handler) {
        Item raw = null;
        ObjectArrayList<ItemStack> shown = null;
        for (int i = 0; broken != null && i < drops.size(); i++) {
            ItemStack drop = drops.get(i);
            if (asBefore(broken, drop) == null) continue;
            if (shown == null) shown = new ObjectArrayList<>(drops);
            raw = drop.getItem();
            shown.set(i, new ItemStack(broken.getBlock(), drop.getCount()));
        }
        if (shown == null) return handler.apply(drops);
        Item ore = broken.getBlock().asItem();
        ObjectArrayList<ItemStack> left = handler.apply(shown);
        if (left == null) return null;
        ObjectArrayList<ItemStack> now = new ObjectArrayList<>(left.size());
        for (ItemStack stack : left) now.add(stack != null && stack.is(ore) ? new ItemStack(raw, stack.getCount()) : stack);
        return now;
    }

    /** Whether a mod's class was written for a version of the in-place pipeline in which iron and gold ore dropped themselves. */
    public static boolean droppedItself(String writtenFor) {
        return switch (writtenFor) {
            case "1.16.5", "1.15.2", "1.14.4", "1.13.2" -> true;
            default -> false;
        };
    }
}
