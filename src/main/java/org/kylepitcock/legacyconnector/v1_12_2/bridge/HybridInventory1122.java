package org.kylepitcock.legacyconnector.v1_12_2.bridge;

import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraftforge.items.IItemHandler;
import legacyconnector.v1_12_2.net.minecraftforge.items.IItemHandlerModifiable;
import org.kylepitcock.legacyconnector.core.crossversion.CrossVersion;

/**
 * A 1.12.2 add-on's tile entity built on a 1.7.10 mod's tile entity (Incorporeal's corporea liar, a red string of the hosted 1.7.10 Botania) is a
 * tile of the 1.7.10 world, where mods find inventories by {@code instanceof IInventory}; 1.12.2 code finds them through the item handler
 * capability the tile answers. The loader gives such a class the 1.7.10 {@code IInventory} ({@code CrossVersionCalls}), each method calling here
 * with the tile's own item handler ({@link Source#mcc$items()}), as 1.12.2 Forge's {@code InvWrapper} relates the two the other way round.
 */
public final class HybridInventory1122 {
    private HybridInventory1122() {}

    /** Added to the tile class: its item handler for no side, or null. */
    public interface Source {
        Object mcc$items();
    }

    private static IItemHandler handler(Object self) {
        try {
            return ((Source) self).mcc$items() instanceof IItemHandler h ? h : null;
        } catch (RuntimeException e) {
            return null; // a tile whose bound inventory went away answers nothing
        }
    }

    private static legacyconnector.v1_7_10.net.minecraft.item.ItemStack down(ItemStack s) {
        if (s == null || s.isEmpty()) return null;
        return (legacyconnector.v1_7_10.net.minecraft.item.ItemStack) CrossVersion.convert(s, legacyconnector.v1_7_10.net.minecraft.item.ItemStack.class);
    }

    private static ItemStack up(legacyconnector.v1_7_10.net.minecraft.item.ItemStack s) {
        if (s == null) return ItemStack.EMPTY;
        Object out = CrossVersion.convert(s, ItemStack.class);
        return out == null ? ItemStack.EMPTY : (ItemStack) out;
    }

    public static int getSizeInventory(Object self) {
        IItemHandler h = handler(self);
        return h == null ? 0 : h.getSlots();
    }

    public static legacyconnector.v1_7_10.net.minecraft.item.ItemStack getStackInSlot(Object self, int slot) {
        IItemHandler h = handler(self);
        return h == null || slot < 0 || slot >= h.getSlots() ? null : down(h.getStackInSlot(slot));
    }

    public static legacyconnector.v1_7_10.net.minecraft.item.ItemStack decrStackSize(Object self, int slot, int amount) {
        IItemHandler h = handler(self);
        return h == null || slot < 0 || slot >= h.getSlots() ? null : down(h.extractItem(slot, amount, false));
    }

    public static legacyconnector.v1_7_10.net.minecraft.item.ItemStack getStackInSlotOnClosing(Object self, int slot) {
        return null; // a tile's inventory keeps its stacks when a GUI closes
    }

    public static void setInventorySlotContents(Object self, int slot, legacyconnector.v1_7_10.net.minecraft.item.ItemStack stack) {
        IItemHandler h = handler(self);
        if (h == null || slot < 0 || slot >= h.getSlots()) return;
        ItemStack s = up(stack);
        if (h instanceof IItemHandlerModifiable m) {
            m.setStackInSlot(slot, s);
            return;
        }
        // a plain handler: empty the slot, then put the stack in
        ItemStack here = h.getStackInSlot(slot);
        if (!here.isEmpty()) h.extractItem(slot, here.getCount(), false);
        if (!s.isEmpty()) h.insertItem(slot, s, false);
    }

    public static String getInventoryName(Object self) {
        return "container." + self.getClass().getSimpleName();
    }

    public static boolean hasCustomInventoryName(Object self) {
        return false;
    }

    public static int getInventoryStackLimit(Object self) {
        IItemHandler h = handler(self);
        return h == null || h.getSlots() == 0 ? 64 : h.getSlotLimit(0);
    }

    public static boolean isUseableByPlayer(Object self, legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer player) {
        return false; // no GUI of its own
    }

    public static void openInventory(Object self) {}

    public static void closeInventory(Object self) {}

    public static boolean isItemValidForSlot(Object self, int slot, legacyconnector.v1_7_10.net.minecraft.item.ItemStack stack) {
        IItemHandler h = handler(self);
        if (h == null || slot < 0 || slot >= h.getSlots()) return false;
        ItemStack s = up(stack);
        return s.isEmpty() || h.insertItem(slot, s, true).getCount() < s.getCount();
    }
}
