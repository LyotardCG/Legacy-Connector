package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.alchemy.Potions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** The numbers of 1.7.10's splash potions: gunpowder is "+14&13-13", so a brewed one has bit 14 and no longer bit 13. */
class SplashPotions1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    /** The creative list's: kinds 0 to 15, plain, stronger and longer. */
    @Test
    void aSplashPotionHasTheNumberItWasBrewedWith() {
        for (int damage : new int[] {16384, 16385, 16388, 16388 | 32, 16388 | 64, 16389, 16389 | 32, 16396, 16398 | 64}) {
            var stack = new ItemStack(Items.potionitem, 1, damage);
            assertTrue(ItemStack.mcc$toModern(stack).is(net.minecraft.world.item.Items.SPLASH_POTION), damage + "");
            assertEquals(damage, stack.getItemDamage());
        }
    }

    @Test
    void numbersOfEarlierBuildsAreStillRead() {
        var stack = ItemStack.mcc$toModern(new ItemStack(Items.potionitem, 1, 24580));
        assertEquals(Potions.POISON, stack.get(DataComponents.POTION_CONTENTS).potion().orElseThrow());
        assertTrue(stack.is(net.minecraft.world.item.Items.SPLASH_POTION));
    }

    @Test
    void whatOneDrinksIsAsItWas() {
        for (int damage : new int[] {0, 16, 32, 8192, 8196, 8228, 8260}) assertEquals(damage, new ItemStack(Items.potionitem, 1, damage).getItemDamage());
    }
}
