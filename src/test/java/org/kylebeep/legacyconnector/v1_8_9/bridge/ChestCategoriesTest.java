package org.kylebeep.legacyconnector.v1_8_9.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Random;
import org.junit.jupiter.api.Test;

/** A chest filled from a Forge loot category gets the modern loot table: the list handed out must still name its category (lost once in 1.7.10). */
class ChestCategoriesTest {
    @Test
    void a1710ListNamesItsCategory() {
        var hooks = new legacyconnector.v1_7_10.net.minecraftforge.common.ChestGenHooks("dungeonChest");
        var items = hooks.getItems(new Random(1));
        assertEquals("dungeonChest", legacyconnector.v1_7_10.net.minecraftforge.common.ChestGenHooks.mcc$categoryOf(items));
        assertNull(legacyconnector.v1_7_10.net.minecraftforge.common.ChestGenHooks.mcc$categoryOf(items.clone()));
    }

    @Test
    void a189ListNamesItsCategoryUntilTheModExtendsIt() {
        var hooks = new legacyconnector.v1_12_2.net.minecraftforge.common.ChestGenHooks("dungeonChest");
        var items = hooks.getItems(new Random(1));
        String category = legacyconnector.v1_12_2.net.minecraftforge.common.ChestGenHooks.mcc$categoryOf(items);
        assertEquals("minecraft:chests/simple_dungeon", ChestLoot189.tableFor(category));
        items.add(null);
        assertNull(legacyconnector.v1_12_2.net.minecraftforge.common.ChestGenHooks.mcc$categoryOf(items));
        assertNull(ChestLoot189.tableFor("aModsOwnCategory"));
    }
}
