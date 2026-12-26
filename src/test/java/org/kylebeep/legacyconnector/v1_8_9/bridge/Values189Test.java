package org.kylebeep.legacyconnector.v1_8_9.bridge;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.UUID;
import legacyconnector.v1_12_2.net.minecraft.inventory.ClickType;
import legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot;
import legacyconnector.v1_12_2.net.minecraft.util.LongHashMap;
import legacyconnector.v1_12_2.net.minecraft.util.WeightedRandom;
import org.junit.jupiter.api.Test;

/** The numbers and texts 1.8 used where 1.9 has a type of its own. */
class Values189Test {
    @Test
    void equipmentCountsFromTheFeetArmourTypesFromTheHead() {
        assertEquals(EntityEquipmentSlot.FEET, Redirects189.slotOfIndex(1));
        assertEquals(EntityEquipmentSlot.HEAD, Redirects189.slotOfIndex(4));
        assertEquals(EntityEquipmentSlot.MAINHAND, Redirects189.slotOfIndex(0));
        assertEquals(EntityEquipmentSlot.HEAD, Redirects189.slotOfArmorType(0));
        for (int i = 0; i < 5; i++) assertEquals(i, Redirects189.slotIndexOf(Redirects189.slotOfIndex(i)));
        for (int i = 0; i < 4; i++) assertEquals(i, Redirects189.armorTypeOf(Redirects189.slotOfArmorType(i)));
        assertEquals(-1, Redirects189.armorTypeOf(EntityEquipmentSlot.OFFHAND));
    }

    @Test
    void clickModesAndPushReactions() {
        assertEquals(ClickType.PICKUP, Redirects189.clickType(0));
        assertEquals(ClickType.QUICK_MOVE, Redirects189.clickType(1));
        assertEquals(ClickType.PICKUP_ALL, Redirects189.clickType(6));
        assertEquals(ClickType.PICKUP, Redirects189.clickType(99));
        for (int i = 0; i < 3; i++) assertEquals(i, Redirects189.mobilityFlag(Redirects189.pushReaction(i)));
    }

    @Test
    void ownersAreTexts() {
        UUID id = new UUID(1, 2);
        assertEquals(id, Redirects189.ownerUuid(Redirects189.ownerName(id)));
        assertEquals("", Redirects189.ownerName(null));
        assertNull(Redirects189.ownerUuid(""));
        assertNull(Redirects189.ownerUuid("Steve"));
    }

    @Test
    void potionsByDamage() {
        assertEquals("harming", Redirects189.potionName(32732)); // the four a 1.8 witch throws
        assertEquals("poison", Redirects189.potionName(32660));
        assertEquals("slowness", Redirects189.potionName(32698));
        assertEquals("weakness", Redirects189.potionName(32696));
        assertEquals("strong_healing", Redirects189.potionName(16421));
        assertEquals("long_night_vision", Redirects189.potionName(8262));
        assertEquals("water", Redirects189.potionName(0));
    }

    @Test
    void aWeightIsTheNearestRarity() {
        for (int weight : new int[] {10, 5, 2, 1}) assertEquals(weight, Redirects189.rarity(weight).getWeight());
        assertEquals(10, Redirects189.rarity(30).getWeight());
    }

    @Test
    void theLongMapAndTheCollectionForms() {
        LongHashMap map = new LongHashMap();
        map.add(1L << 40, "a");
        assertTrue(map.containsItem(1L << 40));
        assertEquals("a", map.remove(1L << 40));
        assertEquals(0, map.getNumHashElements());
        var one = new WeightedRandom.Item(3);
        java.util.Collection<WeightedRandom.Item> all = new java.util.LinkedHashSet<>(List.of(one));
        assertSame(one, WeightedRandom.getRandomItem(new java.util.Random(1), all));
    }
}
