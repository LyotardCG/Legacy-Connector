package org.kylebeep.legacyconnector.v1_12_2.gui;

import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.inventory.ClickType;
import legacyconnector.v1_12_2.net.minecraft.inventory.ContainerEnchantment;
import legacyconnector.v1_12_2.net.minecraft.inventory.IInventory;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.EnchantmentMenu;
import org.kylebeep.legacyconnector.mixin.EnchantmentMenuAccess1122;

/** An open enchanting table as 1.12.2's {@link ContainerEnchantment}: its world and position, the item and lapis, and the three offers. Slots and clicks are the modern menu's. */
public class ModernEnchantmentContainer1122 extends ContainerEnchantment implements ModernMenuView1122 {
    private final EnchantmentMenu modern;

    ModernEnchantmentContainer1122(EnchantmentMenu modern) {
        this(modern, ((Object) modern) instanceof EnchantmentMenuAccess1122 a ? a.legacyconnector$access() : ContainerLevelAccess.NULL);
    }

    private ModernEnchantmentContainer1122(EnchantmentMenu modern, ContainerLevelAccess access) {
        super(MenuParts1122.inventory(modern, modern.slots.get(0).container, null), MenuParts1122.world(modern, access), MenuParts1122.pos(access));
        this.modern = modern;
        this.windowId = modern.containerId;
        this.enchantLevels = modern.costs; // the menu's own arrays: what a mod writes is what the table asks for
        this.worldClue = modern.levelClue;
        mcc$sync();
    }

    @Override
    public AbstractContainerMenu mcc$modern() {
        return modern;
    }

    @Override
    public void mcc$sync() {
        MenuParts1122.addSlots(this, modern, tableInventory);
        xpSeed = modern.getEnchantmentSeed();
        for (int i = 0; i < enchantClue.length; i++) enchantClue[i] = MenuParts1122.enchantment(modern, modern.enchantClue[i]);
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
    public boolean enchantItem(EntityPlayer player, int id) {
        return ModernMenuView1122.button(modern, player, id);
    }
}
