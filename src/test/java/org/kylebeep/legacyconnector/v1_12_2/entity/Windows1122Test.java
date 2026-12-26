package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.inventory.InventoryBasic;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.BrewingStandMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.DispenserMenu;
import net.minecraft.world.inventory.FurnaceMenu;
import net.minecraft.world.inventory.HopperMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.gui.LegacyInventory1122;

/** Which window a mod's inventory opens: by its GUI id as {@code EntityPlayerSP.displayGUIChest} chose it, with as many slots as {@code ContainerChest} made. */
class Windows1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    private static final class Box extends InventoryBasic {
        private Box(int slots) {
            super("box", false, slots);
        }

        @Override
        public int getField(int id) {
            return 10 + id;
        }
    }

    private static AbstractContainerMenu open(String id, int slots) throws ReflectiveOperationException {
        var player = Allocated.of(ServerPlayer.class);
        Allocated.set(player, Entity.class, "level", BlocksLevel.of(Map.of()).withWorldData().withServer());
        var box = new Box(slots);
        return Windows1122.window(id, box, LegacyInventory1122.of(box), null).createMenu(1, new Inventory(player), player);
    }

    /** Scape and Run Parasites' cyst: 40 slots under an id of its own. */
    @Test
    void anIdOfItsOwnIsAChestOfItsFullRows() throws ReflectiveOperationException {
        assertEquals(4, assertInstanceOf(ChestMenu.class, open("mod:box", 40)).getRowCount());
        assertEquals(3, assertInstanceOf(ChestMenu.class, open("minecraft:chest", 27)).getRowCount());
        assertEquals(6, assertInstanceOf(ChestMenu.class, open("mod:box", 80)).getRowCount());
        assertEquals(1, assertInstanceOf(ChestMenu.class, open("mod:box", 3)).getRowCount());
    }

    @Test
    void theGamesIdsHaveTheirOwnWindows() throws ReflectiveOperationException {
        assertInstanceOf(DispenserMenu.class, open("minecraft:dispenser", 9));
        assertInstanceOf(DispenserMenu.class, open("minecraft:dropper", 9));
        assertInstanceOf(HopperMenu.class, open("minecraft:hopper", 5));
        assertInstanceOf(ShulkerBoxMenu.class, open("minecraft:shulker_box", 27));
        assertEquals(10, assertInstanceOf(BrewingStandMenu.class, open("minecraft:brewing_stand", 5)).getBrewingTicks());
        assertEquals(11, ((BrewingStandMenu) open("minecraft:brewing_stand", 5)).getFuel());
    }

    @Test
    void aFurnaceShowsItsFireAndNothingGoesIntoItsOutput() throws ReflectiveOperationException {
        var menu = assertInstanceOf(FurnaceMenu.class, open("minecraft:furnace", 3));
        assertTrue(menu.isLit());
        assertEquals(12.0F / 13.0F, menu.getBurnProgress(), 1.0E-6F);
        assertEquals(2, menu.slots.get(2).index);
        assertEquals(2, menu.slots.get(2).getContainerSlot());
        assertFalse(menu.slots.get(2).mayPlace(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_INGOT)));
        assertEquals(39, menu.slots.size());
    }
}
