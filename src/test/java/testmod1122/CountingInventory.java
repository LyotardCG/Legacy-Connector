package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.inventory.ISidedInventory;
import legacyconnector.v1_12_2.net.minecraft.inventory.InventoryBasic;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;

/** A chest that counts its change calls. */
public class CountingInventory extends InventoryBasic {
    public int marked;
    public boolean closed;

    public CountingInventory(int slots) {
        super("counting", false, slots);
    }

    @Override
    public void markDirty() {
        marked++;
    }

    @Override
    public boolean isItemValidForSlot(int index, ItemStack stack) {
        return !closed;
    }

    /** From above only the last slot, from elsewhere none. */
    public static class Sided extends CountingInventory implements ISidedInventory {
        public Sided(int slots) {
            super(slots);
        }

        @Override
        public int[] getSlotsForFace(EnumFacing side) {
            return side == EnumFacing.UP ? new int[] {getSizeInventory() - 1} : new int[0];
        }

        @Override
        public boolean canInsertItem(int index, ItemStack stack, EnumFacing direction) {
            return true;
        }

        @Override
        public boolean canExtractItem(int index, ItemStack stack, EnumFacing direction) {
            return true;
        }
    }
}
