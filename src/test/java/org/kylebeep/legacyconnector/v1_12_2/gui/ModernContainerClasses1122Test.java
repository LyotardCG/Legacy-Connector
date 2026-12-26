package org.kylebeep.legacyconnector.v1_12_2.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;

import legacyconnector.v1_12_2.net.minecraft.inventory.Container;
import legacyconnector.v1_12_2.net.minecraft.inventory.ContainerBeacon;
import legacyconnector.v1_12_2.net.minecraft.inventory.ContainerBrewingStand;
import legacyconnector.v1_12_2.net.minecraft.inventory.ContainerChest;
import legacyconnector.v1_12_2.net.minecraft.inventory.ContainerDispenser;
import legacyconnector.v1_12_2.net.minecraft.inventory.ContainerEnchantment;
import legacyconnector.v1_12_2.net.minecraft.inventory.ContainerFurnace;
import legacyconnector.v1_12_2.net.minecraft.inventory.ContainerHopper;
import legacyconnector.v1_12_2.net.minecraft.inventory.ContainerMerchant;
import legacyconnector.v1_12_2.net.minecraft.inventory.ContainerRepair;
import legacyconnector.v1_12_2.net.minecraft.inventory.ContainerShulkerBox;
import legacyconnector.v1_12_2.net.minecraft.inventory.ContainerWorkbench;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A 1.12.2 mod asks {@code player.openContainer instanceof ContainerChest} (or Workbench, Merchant) about the game's own menus (#178). */
class ModernContainerClasses1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void chest() {
        SimpleContainer chest = new SimpleContainer(27);
        chest.setItem(5, new ItemStack(Items.STICK, 3));
        ChestMenu menu = ChestMenu.threeRows(1, new Inventory(null), chest);
        ContainerChest view = assertInstanceOf(ContainerChest.class, ModernContainer1122.of(menu));
        assertSame(view, ModernContainer1122.of(menu));
        assertEquals(63, view.inventorySlots.size());
        assertEquals(27, view.getLowerChestInventory().getSizeInventory());
        assertEquals(3, view.getLowerChestInventory().getStackInSlot(5).getCount());
        assertSame(view.getLowerChestInventory(), view.inventorySlots.get(5).inventory);
    }

    @Test
    void workbench() {
        CraftingMenu menu = new CraftingMenu(1, new Inventory(null));
        ContainerWorkbench view = assertInstanceOf(ContainerWorkbench.class, ModernContainer1122.of(menu));
        assertEquals(46, view.inventorySlots.size());
        assertEquals(9, view.craftMatrix.getSizeInventory());
        menu.slots.get(3).container.setItem(2, new ItemStack(Items.STICK, 7));
        assertEquals(7, view.craftMatrix.getStackInSlot(2).getCount());
        assertEquals(true, view.craftResult.isEmpty());
    }

    @Test
    void merchant() {
        MerchantMenu menu = new MerchantMenu(1, new Inventory(null));
        ContainerMerchant view = assertInstanceOf(ContainerMerchant.class, ModernContainer1122.of(menu));
        assertEquals(39, view.inventorySlots.size());
        assertEquals(3, view.getMerchantInventory().getSizeInventory());
    }

    private static <T extends Container> T view(Class<T> type, net.minecraft.world.inventory.AbstractContainerMenu menu, int slots) {
        T view = assertInstanceOf(type, ModernContainer1122.of(menu));
        assertSame(view, ModernContainer1122.of(menu));
        assertEquals(menu.containerId, view.windowId);
        assertEquals(slots, view.inventorySlots.size());
        for (int i = 0; i < slots; i++) assertEquals(i, view.inventorySlots.get(i).slotNumber);
        return view;
    }

    @Test
    void plainInventories() {
        Inventory player = new Inventory(null);
        view(ContainerHopper.class, new net.minecraft.world.inventory.HopperMenu(3, player), 41);
        view(ContainerDispenser.class, new net.minecraft.world.inventory.DispenserMenu(4, player), 45);
        view(ContainerShulkerBox.class, new net.minecraft.world.inventory.ShulkerBoxMenu(5, player), 63);
        view(ContainerBeacon.class, new net.minecraft.world.inventory.BeaconMenu(6, player), 37);
    }

    @Test
    void anvil() {
        var menu = new net.minecraft.world.inventory.AnvilMenu(2, new Inventory(null));
        ContainerRepair view = view(ContainerRepair.class, menu, 39);
        menu.setMaximumCost(12);
        assertEquals(0, view.maximumCost);
        assertSame(view, ModernContainer1122.of(menu));
        assertEquals(12, view.maximumCost);
        assertSame(view.inventorySlots.get(0).inventory, view.inventorySlots.get(1).inventory);
    }

    @Test
    void enchantingTable() throws ReflectiveOperationException {
        // the menu asks its player for the enchantment seed: a player object without a world is enough
        var f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        var player = (net.minecraft.world.entity.player.Player) ((sun.misc.Unsafe) f.get(null)).allocateInstance(net.minecraft.server.level.ServerPlayer.class);
        var menu = new net.minecraft.world.inventory.EnchantmentMenu(2, new Inventory(player));
        ContainerEnchantment view = view(ContainerEnchantment.class, menu, 38);
        assertSame(view.tableInventory, view.inventorySlots.get(1).inventory);
        assertEquals(2, view.tableInventory.getSizeInventory());
        menu.costs[1] = 9;
        assertEquals(9, view.enchantLevels[1]);
        assertEquals(-1, view.enchantClue[0]);
    }
}
