package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** The beacon's payment is the item's own answer. */
class BeaconPayment1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void theFourVanillaItemsPay() {
        for (Item item : new Item[] {Items.EMERALD, Items.DIAMOND, Items.GOLD_INGOT, Items.IRON_INGOT}) assertTrue(item.isBeaconPayment(ItemStack.EMPTY), String.valueOf(item));
        assertFalse(Items.STICK.isBeaconPayment(ItemStack.EMPTY));
    }

    @Test
    void aModsItemPaysWhenItSaysSo() {
        assertTrue(ToolTags1122.beaconPayment(new Item() {
            @Override public boolean isBeaconPayment(ItemStack stack) { return true; }
        }, 0));
        assertFalse(ToolTags1122.beaconPayment(new Item(), 0));
        assertFalse(ToolTags1122.beaconPayment(new Item() {
            @Override public boolean isBeaconPayment(ItemStack stack) { throw new IllegalStateException("needs a world"); }
        }, 0));
    }
}
