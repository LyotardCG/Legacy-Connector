package org.kylebeep.legacyconnector.v1_12_2.gui;

import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.inventory.ClickType;
import legacyconnector.v1_12_2.net.minecraft.inventory.ContainerRepair;
import legacyconnector.v1_12_2.net.minecraft.inventory.IInventory;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import org.kylebeep.legacyconnector.mixin.ItemCombinerMenuAccess1122;

/** An open anvil as 1.12.2's {@link ContainerRepair}: its world and position, inputs, cost and name are the modern anvil's. Slots and clicks are the modern menu's. */
public class ModernRepairContainer1122 extends ContainerRepair implements ModernMenuView1122 {
    private final AnvilMenu modern;
    private final IInventory own;

    ModernRepairContainer1122(AnvilMenu modern) {
        this(modern, ((Object) modern) instanceof ItemCombinerMenuAccess1122 a ? a.legacyconnector$access() : ContainerLevelAccess.NULL,
                MenuParts1122.inventory(modern, modern.slots.get(0).container, null));
    }

    private ModernRepairContainer1122(AnvilMenu modern, ContainerLevelAccess access, IInventory own) {
        super(own, new ModernGrid1122.Result(modern.slots.get(modern.getResultSlot()).container), MenuParts1122.world(modern, access), MenuParts1122.pos(access),
                MenuParts1122.player(modern));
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
        maximumCost = modern.getCost();
        materialCost = modern.repairItemCountCost;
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

    @Override
    public void updateRepairOutput() {
        modern.createResult();
        mcc$sync();
    }

    @Override
    public void updateItemName(String newName) {
        modern.setItemName(newName == null ? "" : newName);
        mcc$sync();
    }
}
