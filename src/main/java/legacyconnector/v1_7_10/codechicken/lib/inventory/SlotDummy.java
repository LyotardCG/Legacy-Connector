package legacyconnector.v1_7_10.codechicken.lib.inventory;

import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.inventory.IInventory;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;

/** A slot that shows an item as a setting: clicks set, raise or lower it, and nothing is taken from the player. */
public class SlotDummy extends SlotHandleClicks {
    public final int stackLimit;

    public SlotDummy(IInventory inv, int slot, int x, int y) {
        this(inv, slot, x, y, 64);
    }

    public SlotDummy(IInventory inv, int slot, int x, int y, int limit) {
        super(inv, slot, x, y);
        stackLimit = limit;
    }

    @Override
    public ItemStack slotClick(ContainerExtended container, EntityPlayer player, int button, int modifier) {
        slotClick(player.inventory.getItemStack(), button, modifier == 1);
        return null;
    }

    public void slotClick(ItemStack held, int button, boolean shift) {
        ItemStack shown = getStack();
        boolean right = button == 1;
        if (held != null && (shown == null || !InventoryUtils.canStack(held, shown))) {
            int size = shift ? held.getMaxStackSize() * 16 : ItemStack.mcc$get$stackSize(held);
            putStack(InventoryUtils.copyStack(held, right ? 1 : Math.min(size, stackLimit)));
        } else if (shown != null) {
            int step = (held == null ? 1 : ItemStack.mcc$get$stackSize(held)) * (shift ? 16 : 1);
            // an empty hand lowers with the right button and raises with the left, as a held stack does
            int size = ItemStack.mcc$get$stackSize(shown) + (right ? -step : step);
            putStack(size <= 0 ? null : InventoryUtils.copyStack(shown, size));
        }
    }

    @Override
    public void putStack(ItemStack stack) {
        if (stack != null && ItemStack.mcc$get$stackSize(stack) > stackLimit) stack = InventoryUtils.copyStack(stack, stackLimit);
        super.putStack(stack);
    }
}
