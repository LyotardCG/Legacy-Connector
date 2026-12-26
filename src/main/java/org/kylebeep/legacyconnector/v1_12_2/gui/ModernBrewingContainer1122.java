package org.kylebeep.legacyconnector.v1_12_2.gui;

import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.inventory.ClickType;
import legacyconnector.v1_12_2.net.minecraft.inventory.ContainerBrewingStand;
import legacyconnector.v1_12_2.net.minecraft.inventory.IInventory;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.BrewingStandMenu;
import org.kylebeep.legacyconnector.mixin.BrewingStandMenuAccess1122;

/** An open brewing stand as 1.12.2's {@link ContainerBrewingStand}, over the stand's tile entity on the server. Slots and clicks are the modern menu's. */
public class ModernBrewingContainer1122 extends ContainerBrewingStand implements ModernMenuView1122 {
    private final BrewingStandMenu modern;
    private final IInventory own;

    ModernBrewingContainer1122(BrewingStandMenu modern) {
        this(modern, MenuParts1122.inventory(modern, modern.slots.get(0).container, ((Object) modern) instanceof BrewingStandMenuAccess1122 a ? a.legacyconnector$data() : null));
    }

    private ModernBrewingContainer1122(BrewingStandMenu modern, IInventory own) {
        super(own);
        this.modern = modern;
        this.own = own;
        this.windowId = modern.containerId;
        mcc$sync();
    }

    @Override
    public AbstractContainerMenu mcc$modern() {
        return modern;
    }

    @Override
    public void mcc$sync() {
        MenuParts1122.addSlots(this, modern, own);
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
}
