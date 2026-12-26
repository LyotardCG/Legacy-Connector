package legacyconnector.v1_7_10.codechicken.lib.inventory;

import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.inventory.IInventory;
import legacyconnector.v1_7_10.net.minecraft.inventory.Slot;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;

/** A slot of a {@link ContainerExtended} that decides itself what a click does. */
public abstract class SlotHandleClicks extends Slot {
    public SlotHandleClicks(IInventory inv, int slot, int x, int y) {
        super(inv, slot, x, y);
    }

    public abstract ItemStack slotClick(ContainerExtended container, EntityPlayer player, int button, int modifier);
}
