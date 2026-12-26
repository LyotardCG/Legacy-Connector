package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.inventory.Container;
import legacyconnector.v1_12_2.net.minecraft.inventory.IInventory;
import legacyconnector.v1_12_2.net.minecraft.inventory.Slot;

/** A container that shows the slots of an inventory. */
public class SlotsContainer extends Container {
    public void show(IInventory inventory) {
        for (int i = 0; i < inventory.getSizeInventory(); i++) addSlotToContainer(new Slot(inventory, i, 0, 0));
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return true;
    }
}
