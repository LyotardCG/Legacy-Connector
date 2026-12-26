package org.kylebeep.legacyconnector.v1_12_2.gui;

import legacyconnector.v1_12_2.net.minecraft.entity.passive.AbstractHorse;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.inventory.ClickType;
import legacyconnector.v1_12_2.net.minecraft.inventory.ContainerHorseInventory;
import legacyconnector.v1_12_2.net.minecraft.inventory.IInventory;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.HorseInventoryMenu;
import org.kylebeep.legacyconnector.mixin.HorseInventoryMenuAccess1122;
import org.kylebeep.legacyconnector.v1_12_2.bridge.EntityBridge1122;

/** An open horse, donkey or llama inventory as 1.12.2's {@link ContainerHorseInventory}: its {@code horse} and the saddle, armour and chest slots as one inventory. Slots and clicks are the modern menu's. */
public class ModernHorseContainer1122 extends ContainerHorseInventory implements ModernMenuView1122 {
    private final HorseInventoryMenu modern;
    private final IInventory own;

    ModernHorseContainer1122(HorseInventoryMenu modern, AbstractHorse horse) {
        this(modern, horse, MenuParts1122.inventory(modern, new MenuParts1122.Slots(modern, modern.slots.size() - 36), null));
    }

    private ModernHorseContainer1122(HorseInventoryMenu modern, AbstractHorse horse, IInventory own) {
        super(own, horse);
        this.modern = modern;
        this.own = own;
        this.windowId = modern.containerId;
        mcc$sync();
    }

    /** The view, or null when the animal is none 1.12.2 knows as a horse. */
    static ModernHorseContainer1122 of(HorseInventoryMenu modern) {
        var animal = ((Object) modern) instanceof HorseInventoryMenuAccess1122 a ? a.legacyconnector$horse() : null;
        return animal != null && EntityBridge1122.wrap(animal) instanceof AbstractHorse horse ? new ModernHorseContainer1122(modern, horse) : null;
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
