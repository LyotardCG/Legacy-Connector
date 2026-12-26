package org.kylebeep.legacyconnector.v1_12_2.gui;

import legacyconnector.v1_12_2.net.minecraft.inventory.Container;
import legacyconnector.v1_12_2.net.minecraft.inventory.InventoryCraftResult;
import legacyconnector.v1_12_2.net.minecraft.inventory.InventoryCrafting;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;

/** The crafting grid of a modern menu as the {@code craftMatrix} of the menu's 1.12.2 view: what lies in the one lies in the other. */
final class ModernGrid1122 extends InventoryCrafting {
    private final ModernInventory1122 view;

    ModernGrid1122(Container eventHandler, net.minecraft.world.Container modern, int width, int height) {
        super(eventHandler, width, height);
        this.view = ModernInventory1122.of(modern);
    }

    @Override
    public boolean isEmpty() {
        return view.isEmpty();
    }

    @Override
    public ItemStack getStackInSlot(int index) {
        return view.getStackInSlot(index);
    }

    @Override
    public ItemStack decrStackSize(int index, int count) {
        return view.decrStackSize(index, count);
    }

    @Override
    public ItemStack removeStackFromSlot(int index) {
        return view.removeStackFromSlot(index);
    }

    @Override
    public void setInventorySlotContents(int index, ItemStack stack) {
        view.setInventorySlotContents(index, stack);
    }

    @Override
    public void clear() {
        view.clear();
    }

    /** The result slot of a modern menu as {@code craftResult}. */
    static final class Result extends InventoryCraftResult {
        private final ModernInventory1122 view;

        Result(net.minecraft.world.Container modern) {
            this.view = ModernInventory1122.of(modern);
        }

        @Override
        public boolean isEmpty() {
            return view.isEmpty();
        }

        @Override
        public ItemStack getStackInSlot(int index) {
            return view.getStackInSlot(index);
        }

        @Override
        public ItemStack decrStackSize(int index, int count) {
            return view.decrStackSize(index, count);
        }

        @Override
        public ItemStack removeStackFromSlot(int index) {
            return view.removeStackFromSlot(index);
        }

        @Override
        public void setInventorySlotContents(int index, ItemStack stack) {
            view.setInventorySlotContents(index, stack);
        }

        @Override
        public void clear() {
            view.clear();
        }
    }
}
