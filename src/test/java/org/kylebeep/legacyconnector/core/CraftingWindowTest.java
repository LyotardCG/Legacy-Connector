package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.adapter.LegacyRecipes1122;

/** A legacy recipe finds the crafting table it is asked for in its grid ({@code inv.eventHandler}). */
class CraftingWindowTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static Object handler(Object grid) throws ReflectiveOperationException {
        var f = grid.getClass().getDeclaredField("eventHandler");
        f.setAccessible(true);
        return f.get(grid);
    }

    @Test
    void gridNamesTheWindow() throws ReflectiveOperationException {
        CraftingMenu menu = new CraftingMenu(1, new Inventory(null));
        CraftingContainer slots = (CraftingContainer) menu.slots.get(1).container;
        var grid1122 = LegacyRecipes1122.class.getDeclaredMethod("grid", CraftingInput.class, int.class, int.class);
        grid1122.setAccessible(true);
        CraftingInput input = CraftingInput.of(1, 1, List.of(new ItemStack(Items.STICK)));
        assertNull(handler(grid1122.invoke(null, input, 0, 0)));
        assertNull(handler(new legacyconnector.v1_7_10.net.minecraft.inventory.InventoryCrafting(slots)));

        var before = CraftingWindow.begin(menu);
        try {
            assertInstanceOf(legacyconnector.v1_12_2.net.minecraft.inventory.ContainerWorkbench.class, handler(grid1122.invoke(null, input, 0, 0)));
            var view = assertInstanceOf(legacyconnector.v1_7_10.net.minecraft.inventory.ContainerWorkbench.class,
                    handler(new legacyconnector.v1_7_10.net.minecraft.inventory.InventoryCrafting(slots)));
            assertSame(view, handler(view.craftMatrix));
        } finally {
            CraftingWindow.end(before);
        }
        assertNull(CraftingWindow.current());
    }
}
