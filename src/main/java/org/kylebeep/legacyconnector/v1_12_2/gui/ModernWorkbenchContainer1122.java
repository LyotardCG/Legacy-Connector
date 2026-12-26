package org.kylebeep.legacyconnector.v1_12_2.gui;

import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.inventory.ClickType;
import legacyconnector.v1_12_2.net.minecraft.inventory.ContainerWorkbench;
import legacyconnector.v1_12_2.net.minecraft.inventory.IInventory;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import org.kylebeep.legacyconnector.mixin.CraftingMenuAccess1122;

/**
 * An open crafting table as 1.12.2's {@link ContainerWorkbench}, with the table's world and position (the server's; a client's table was at
 * {@code BlockPos.ORIGIN} in 1.12 too), and {@code craftMatrix}/{@code craftResult} over the modern grid. Slots and clicks are the modern menu's.
 */
public class ModernWorkbenchContainer1122 extends ContainerWorkbench implements ModernMenuView1122 {
    private final AbstractContainerMenu modern;

    ModernWorkbenchContainer1122(CraftingMenu modern) {
        this(modern, ((Object) modern) instanceof CraftingMenuAccess1122 a ? a.legacyconnector$access() : ContainerLevelAccess.NULL);
    }

    private ModernWorkbenchContainer1122(CraftingMenu modern, ContainerLevelAccess access) {
        super(MenuParts1122.world(modern, access), MenuParts1122.pos(access));
        this.modern = modern;
        this.windowId = modern.containerId;
        this.craftResult = new ModernGrid1122.Result(modern.slots.get(modern.getResultSlotIndex()).container);
        this.craftMatrix = new ModernGrid1122(this, modern.slots.get(modern.getResultSlotIndex() + 1).container, modern.getGridWidth(), modern.getGridHeight());
        mcc$sync();
    }

    @Override
    public AbstractContainerMenu mcc$modern() {
        return modern;
    }

    @Override
    public void mcc$sync() {
        MenuParts1122.addSlots(this, modern, null);
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return ModernMenuView1122.canInteract(modern, player);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        return ModernMenuView1122.transfer(modern, player, index);
    }

    @Override
    public ItemStack slotClick(int slotId, int dragType, ClickType clickType, EntityPlayer player) {
        return ModernMenuView1122.click(this, modern, slotId, dragType, clickType, player);
    }

    @Override
    public void detectAndSendChanges() {
        modern.broadcastChanges();
        if (!listeners.isEmpty()) {
            mcc$sync();
            super.detectAndSendChanges();
        }
    }

    @Override
    public void mcc$tickListeners() {
        if (!listeners.isEmpty()) detectAndSendChanges();
    }

    /** The modern menu gives back what lies in it. */
    @Override
    public void onContainerClosed(EntityPlayer player) {
    }

    /** The modern menu works out the result. */
    @Override
    public void onCraftMatrixChanged(IInventory inventoryIn) {
    }
}
