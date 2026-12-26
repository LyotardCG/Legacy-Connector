package legacyconnector.v1_7_10.codechicken.lib.inventory;

import java.util.stream.IntStream;
import legacyconnector.v1_7_10.net.minecraft.inventory.IInventory;
import legacyconnector.v1_7_10.net.minecraft.inventory.ISidedInventory;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;

/** The slots of an inventory that can be used from one side. */
public class InventoryRange {
    public IInventory inv;
    public int side;
    /** The inventory if it has rules per side, else null. */
    public ISidedInventory sidedInv;
    public int[] slots;

    public InventoryRange(IInventory inv) {
        this(inv, 0);
    }

    public InventoryRange(IInventory inv, int side) {
        this.inv = inv;
        this.side = side;
        if (inv instanceof ISidedInventory sided) {
            sidedInv = sided;
            slots = sided.getAccessibleSlotsFromSide(side);
        } else {
            slots = IntStream.range(0, inv.getSizeInventory()).toArray();
        }
    }

    /** {@code size} slots from the first one on, without rules per side. */
    public InventoryRange(IInventory inv, int first, int size) {
        this.inv = inv;
        slots = IntStream.range(first, first + size).toArray();
    }

    /** The same slots and side of another inventory. */
    public InventoryRange(IInventory inv, InventoryRange access) {
        this.inv = inv;
        slots = access.slots;
        side = access.side;
        if (inv instanceof ISidedInventory sided) sidedInv = sided;
    }

    public boolean canInsertItem(int slot, ItemStack item) {
        return sidedInv == null ? inv.isItemValidForSlot(slot, item) : sidedInv.canInsertItem(slot, item, side);
    }

    public boolean canExtractItem(int slot, ItemStack item) {
        return sidedInv == null ? inv.isItemValidForSlot(slot, item) : sidedInv.canExtractItem(slot, item, side);
    }

    public int lastSlot() {
        int last = 0;
        for (int slot : slots) last = Math.max(last, slot);
        return last;
    }
}
