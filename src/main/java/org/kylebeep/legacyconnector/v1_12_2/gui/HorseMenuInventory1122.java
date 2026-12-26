package org.kylebeep.legacyconnector.v1_12_2.gui;

import legacyconnector.v1_12_2.net.minecraft.inventory.ContainerHorseChest;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import net.minecraft.world.inventory.HorseInventoryMenu;
import org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122;

/**
 * The horse's part of an open horse menu as the client's 1.12.2 horse inventory: saddle, armour, then the bags, named like the horse. The menu's first
 * slots have the same order (the modern game keeps the armour in an inventory of its own).
 */
public final class HorseMenuInventory1122 extends ContainerHorseChest {
    private static final int PLAYER_SLOTS = 36;
    private final HorseInventoryMenu menu;

    public HorseMenuInventory1122(HorseInventoryMenu menu, String title) {
        super(title, Math.max(2, menu.slots.size() - PLAYER_SLOTS));
        this.menu = menu;
        setCustomName(title);
    }

    private boolean has(int index) {
        return menu != null && index >= 0 && index < menu.slots.size() - PLAYER_SLOTS;
    }

    @Override
    public ItemStack getStackInSlot(int index) {
        return has(index) ? Stacks1122.view(menu.getSlot(index).getItem()) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack decrStackSize(int index, int count) {
        return has(index) ? Stacks1122.fromModern(menu.getSlot(index).remove(count)) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeStackFromSlot(int index) {
        return decrStackSize(index, Integer.MAX_VALUE);
    }

    @Override
    public void setInventorySlotContents(int index, ItemStack stack) {
        if (has(index)) menu.getSlot(index).set(Stacks1122.toModernLive(stack));
    }

    @Override
    public boolean isEmpty() {
        for (int i = 0; i < getSizeInventory(); i++) if (!getStackInSlot(i).isEmpty()) return false;
        return true;
    }

    @Override
    public void clear() {
        for (int i = 0; i < getSizeInventory(); i++) setInventorySlotContents(i, ItemStack.EMPTY);
    }
}
