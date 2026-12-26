package org.kylebeep.legacyconnector.v1_7_10.bridge;

import legacyconnector.v1_7_10.net.minecraft.inventory.IInventory;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagList;

/**
 * The contents of the game's own block entities in 1.7.10's saved form. Mods that move a block with what is in it save its tile entity
 * ({@code writeToNBT}), take the block away and load the data at the new place: a view that saved no items lost them.
 */
public final class ViewItems1710 {
    private ViewItems1710() {}

    public static void write(IInventory view, NBTTagCompound tag) {
        NBTTagList items = new NBTTagList();
        for (int slot = 0; slot < view.getSizeInventory(); slot++) {
            ItemStack stack = view.getStackInSlot(slot);
            if (stack == null) continue;
            NBTTagCompound item = new NBTTagCompound();
            item.setByte("Slot", (byte) slot);
            stack.writeToNBT(item);
            items.appendTag(item);
        }
        tag.setTag("Items", items);
        if (view.hasCustomInventoryName()) tag.setString("CustomName", view.getInventoryName());
    }

    /** Data without an item list (a position alone) leaves the contents as they are; {@code modern} is the viewed block entity, which takes the name. */
    public static void read(IInventory view, Object modern, NBTTagCompound tag) {
        if (tag.hasKey("CustomName", 8)) org.kylebeep.legacyconnector.core.TileNames.set(modern, tag.getString("CustomName"));
        if (!tag.hasKey("Items", 9)) return;
        ItemStack[] stacks = new ItemStack[view.getSizeInventory()];
        NBTTagList items = tag.getTagList("Items", 10);
        for (int i = 0; i < items.tagCount(); i++) {
            NBTTagCompound item = items.getCompoundTagAt(i);
            int slot = item.getByte("Slot") & 255;
            if (slot < stacks.length) stacks[slot] = ItemStack.loadItemStackFromNBT(item);
        }
        for (int slot = 0; slot < stacks.length; slot++) {
            if (stacks[slot] != null || view.getStackInSlot(slot) != null) view.setInventorySlotContents(slot, stacks[slot]);
        }
    }
}
