package org.kylebeep.legacyconnector.v1_7_10.bridge;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.enchantment.Enchantment;
import legacyconnector.v1_7_10.net.minecraft.enchantment.EnchantmentHelper;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraftforge.common.IShearable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ToolActions;
import org.kylebeep.legacyconnector.forge.compat.event.BlockDropsEvent;
import net.minecraftforge.event.level.BlockEvent;
import org.kylebeep.legacyconnector.v1_7_10.adapter.LegacyBlockAdapter;
import org.kylebeep.legacyconnector.v1_7_10.adapter.LegacyItemHolder;

/**
 * Forge 1.7.10's {@code ItemShears.onBlockStartBreak}: a block that is {@link IShearable} gives what it says when shears break it. The block was asked
 * while it still stood (leaves and grass read their kind from the world, which is air once the drops are made), and its ordinary drops came as well.
 */
final class Shears1710 {
    private record Sheared(Level level, BlockPos pos, BlockState state, List<net.minecraft.world.item.ItemStack> drops) {}

    /** What the block being broken on this thread gives; the game makes its drops within the same break. */
    private static final ThreadLocal<Sheared> PENDING = new ThreadLocal<>();

    private Shears1710() {}

    static void beforeBreak(BlockEvent.BreakEvent e) {
        // a mod that asks whether a player may break a block (ForgeHooks.onBlockBreakEvent) only had the event posted; the shears were asked by tryHarvestBlock
        if (legacyconnector.v1_7_10.net.minecraftforge.common.ForgeHooks.mcc$inLegacyBreak()) return;
        PENDING.remove();
        if (e.isCanceled() || e.getPlayer() == null || !(e.getLevel() instanceof Level level) || level.isClientSide()) return;
        var held = e.getPlayer().getMainHandItem();
        if (!asks(held, e.getState()) || !(BlockBridge.legacyBlock(e.getState()) instanceof IShearable shearable)) return;
        BlockPos p = e.getPos().immutable();
        try {
            var world = World.mcc$wrap(level);
            ItemStack tool = ItemStack.mcc$wrap(held);
            if (!shearable.isShearable(tool, world, p.getX(), p.getY(), p.getZ())) return;
            var sheared = shearable.onSheared(tool, world, p.getX(), p.getY(), p.getZ(), EnchantmentHelper.getEnchantmentLevel(Enchantment.fortune.effectId, tool));
            List<net.minecraft.world.item.ItemStack> drops = new ArrayList<>();
            if (sheared != null) {
                for (ItemStack s : sheared) {
                    var modern = s == null ? net.minecraft.world.item.ItemStack.EMPTY : s.mcc$modern();
                    if (!modern.isEmpty()) drops.add(modern);
                }
            }
            if (!e.getPlayer().isCreative() && e.getState().canHarvestBlock(level, p, e.getPlayer())) {
                PENDING.set(new Sheared(level, p, e.getState(), drops));
                return;
            }
            // no drops these could join: Forge 1.7.10 asked neither for the game mode (1.12.2 does) nor whether the shears harvest the block
            for (var stack : drops) level.addFreshEntity(dropped(level, p, stack));
        } catch (RuntimeException | LinkageError ex) {
            org.slf4j.LoggerFactory.getLogger("LegacyConnector/Shears").warn("Shearing {} failed: {}", e.getState(), ex.toString());
        }
    }

    static void addDrops(BlockDropsEvent e) {
        Sheared s = PENDING.get();
        if (s == null || s.level != e.getLevel() || !s.pos.equals(e.getPos()) || s.state.getBlock() != e.getState().getBlock()) return;
        PENDING.remove();
        for (var stack : s.drops) e.getDrops().add(dropped(s.level, s.pos, stack));
    }

    /** Somewhere in the block, and not to be picked up at once. */
    private static ItemEntity dropped(Level level, BlockPos p, net.minecraft.world.item.ItemStack stack) {
        var random = level.random;
        var item = new ItemEntity(level, p.getX() + random.nextFloat() * 0.7F + 0.15D, p.getY() + random.nextFloat() * 0.7F + 0.15D,
                p.getZ() + random.nextFloat() * 0.7F + 0.15D, stack);
        item.setDefaultPickUpDelay();
        return item;
    }

    /** Whether the tool is shears; a block of the game is left to its loot table when that knows the tool as shears. */
    static boolean asks(net.minecraft.world.item.ItemStack tool, BlockState state) {
        return isShears(tool) && (state.getBlock() instanceof LegacyBlockAdapter || !tool.canPerformAction(ToolActions.SHEARS_DIG));
    }

    /** Vanilla shears, or a legacy item that is (extends) the shim's ItemShears or declares the "shears" tool class. */
    private static boolean isShears(net.minecraft.world.item.ItemStack stack) {
        var item = stack.getItem();
        if (item instanceof net.minecraft.world.item.ShearsItem) return true;
        if (!(item instanceof LegacyItemHolder h) || !(h.legacyItem() instanceof legacyconnector.v1_7_10.net.minecraft.item.Item legacy)) return false;
        if (legacy instanceof legacyconnector.v1_7_10.net.minecraft.item.ItemShears) return true;
        try {
            var classes = legacy.getToolClasses(ItemStack.mcc$wrap(stack));
            return classes != null && classes.contains("shears");
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }
}
