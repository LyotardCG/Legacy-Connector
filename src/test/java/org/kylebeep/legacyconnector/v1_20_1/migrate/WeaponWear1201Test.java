package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** What a hit takes from a weapon, by the game's class above a mod's, and whose {@code hurtEnemy} an item runs. */
class WeaponWear1201Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    static class Blade extends SwordItem {
        Blade() {
            super(Tiers.IRON, new Item.Properties());
        }

        @Override public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) { return true; }
    }

    static class LongBlade extends Blade {}

    @Test
    void theNumbersOfTheGamesClasses() {
        assertEquals(1, WeaponWear1201.wear(Items.IRON_SWORD));
        assertEquals(1, WeaponWear1201.wear(Items.TRIDENT));
        assertEquals(2, WeaponWear1201.wear(Items.IRON_AXE));
        assertEquals(2, WeaponWear1201.wear(Items.IRON_PICKAXE));
        assertEquals(0, WeaponWear1201.wear(Items.STICK));
        assertFalse(WeaponWear1201.superHurtEnemy(Items.STICK, ItemStack.EMPTY, null, null));
    }

    /** Read in the hoe's {@code hurtEnemy} of 1.13.2, 1.14.4 and 1.15.2, and in 1.16.5's {@code DiggerItem}, whose class it became. */
    @Test
    void aHoeWoreOneBefore116() {
        for (String version : new String[]{"1.13.2", "1.14.4", "1.15.2"}) assertEquals(1, WeaponWear1201.wear(Items.IRON_HOE, version), version);
        for (String version : new String[]{"1.16.5", "1.20.1", "", null}) assertEquals(2, WeaponWear1201.wear(Items.IRON_HOE, version), version);
        assertEquals(2, WeaponWear1201.wear(Items.IRON_AXE, "1.15.2"));
        assertEquals(2, WeaponWear1201.wear(Items.IRON_HOE)); // the game's own
    }

    @Test
    void theClassThatDecidesTheWear() {
        assertSame(Blade.class, WeaponWear1201.declaring(Blade.class));
        assertSame(Blade.class, WeaponWear1201.declaring(LongBlade.class));
        assertSame(SwordItem.class, WeaponWear1201.declaring(SwordItem.class));
        assertFalse(WeaponWear1201.decidesWear(Items.IRON_SWORD)); // the game's own wears in postHurtEnemy
    }
}
