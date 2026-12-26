package legacyconnector.v1_7_10.net.minecraft.inventory;

import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.entity.player.InventoryPlayer;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;

/** The menu of a hopper (1.7.10 {@code ContainerHopper}): its five slots, then the player inventory. */
public class ContainerHopper extends Container {
    private final IInventory field_94538_a;

    public ContainerHopper(InventoryPlayer playerInventory, IInventory hopper) {
        this.field_94538_a = hopper;
        hopper.openInventory();
        for (int col = 0; col < hopper.getSizeInventory(); col++) addSlotToContainer(new Slot(hopper, col, 44 + col * 18, 20));
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlotToContainer(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, row * 18 + 51));
        }
        for (int col = 0; col < 9; col++) addSlotToContainer(new Slot(playerInventory, col, 8 + col * 18, 109));
    }

    /** For a view of a modern menu ({@code ModernContainers1710}): no slots of its own. */
    protected ContainerHopper(IInventory view) {
        this.field_94538_a = view;
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return field_94538_a.isUseableByPlayer(player);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        Slot slot = (Slot) inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) return null;
        ItemStack stack = slot.getStack();
        ItemStack before = stack.copy();
        int own = field_94538_a.getSizeInventory();
        if (index < own ? !mergeItemStack(stack, own, inventorySlots.size(), true) : !mergeItemStack(stack, 0, own, false)) return null;
        if (stack.mcc$count() == 0) slot.putStack(null);
        else slot.onSlotChanged();
        return before;
    }

    @Override
    public void onContainerClosed(EntityPlayer player) {
        super.onContainerClosed(player);
        field_94538_a.closeInventory();
    }
}
