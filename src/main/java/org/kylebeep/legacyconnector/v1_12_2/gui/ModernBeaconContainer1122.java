package org.kylebeep.legacyconnector.v1_12_2.gui;

import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.inventory.ClickType;
import legacyconnector.v1_12_2.net.minecraft.inventory.ContainerBeacon;
import legacyconnector.v1_12_2.net.minecraft.inventory.IInventory;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.BeaconMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import org.kylebeep.legacyconnector.mixin.BeaconMenuAccess1122;
import org.kylebeep.legacyconnector.v1_12_2.bridge.TileViews1122;
import org.kylebeep.legacyconnector.v1_12_2.bridge.WorldBridge1122;

/** An open beacon as 1.12.2's {@link ContainerBeacon}: {@code getTileEntity()} is the beacon's tile entity on the server, the payment and level on the client. Slots and clicks are the modern menu's. */
public class ModernBeaconContainer1122 extends ContainerBeacon implements ModernMenuView1122 {
    private final BeaconMenu modern;
    private final IInventory own;

    ModernBeaconContainer1122(BeaconMenu modern) {
        this(modern, new Payment(modern));
    }

    private ModernBeaconContainer1122(BeaconMenu modern, IInventory own) {
        super(beacon(modern, own));
        this.modern = modern;
        this.own = own;
        this.windowId = modern.containerId;
        mcc$sync();
    }

    private static IInventory beacon(BeaconMenu modern, IInventory own) {
        var access = ((Object) modern) instanceof BeaconMenuAccess1122 a ? a.legacyconnector$access() : ContainerLevelAccess.NULL;
        return access.evaluate((level, pos) -> TileViews1122.view(WorldBridge1122.wrap(level), level.getBlockEntity(pos)) instanceof IInventory tile ? tile : own).orElse(own);
    }

    /** The payment slot with the beacon's values: 0 the pyramid level, 1 the first and 2 the second effect (1.12.2 ids, 0 for none). */
    private static final class Payment extends MenuParts1122.MenuInventory {
        private final BeaconMenu menu;

        Payment(BeaconMenu menu) {
            super(menu, menu.slots.get(0).container, null);
            this.menu = menu;
        }

        @Override
        public int getField(int id) {
            return switch (id) {
                case 0 -> menu.getLevels();
                case 1 -> MenuParts1122.potion(menu.getPrimaryEffect());
                case 2 -> MenuParts1122.potion(menu.getSecondaryEffect());
                default -> 0;
            };
        }

        @Override
        public int getFieldCount() {
            return 3;
        }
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
