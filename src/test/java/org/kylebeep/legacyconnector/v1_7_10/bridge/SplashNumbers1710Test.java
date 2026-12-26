package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.potion.PotionHelper;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A splash potion has the number 1.7.10 gave it: gunpowder takes bit 13 away when it sets bit 14. */
@org.junit.jupiter.api.extension.ExtendWith(org.kylebeep.legacyconnector.NumberTablesReset.class)
class SplashNumbers1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @Test
    void theNumbersStay() {
        for (int number : new int[] {16384, 16388, 16420, 16452, 16385, 16396, 8196, 8228, 8192, 16, 0}) {
            assertEquals(number, new ItemStack(Items.potionitem, 1, number).getItemDamage());
        }
    }

    /** All kinds, tiers and lengths, to drink and to throw: a number means the same potion afterwards, and only one with the same effects may stand for it. */
    @Test
    void everyNumberOfThePotionList() {
        for (int form : new int[] {8192, 16384}) {
            for (int bits : new int[] {0, 32, 64, 96}) {
                for (int kind = 0; kind < 16; kind++) {
                    int number = form | bits | kind;
                    int now = new ItemStack(Items.potionitem, 1, number).getItemDamage();
                    var effects = PotionHelper.getPotionEffects(number, false);
                    assertEquals(effects, PotionHelper.getPotionEffects(now, false), number + " " + now);
                    if (now == number) continue;
                    assertEquals(form & 16384, now & 16384, number + " " + now);
                    if (effects != null) assertEquals(form, now & 24576, number + " " + now);
                    // two numbers for one potion: the longer or stronger form changes nothing, or the kind has no effect
                    boolean twin = effects == null || PotionHelper.getPotionEffects(form | kind | 32, false).equals(PotionHelper.getPotionEffects(form | kind, false))
                            || PotionHelper.getPotionEffects(form | kind | 64, false).equals(PotionHelper.getPotionEffects(form | kind, false));
                    assertTrue(twin, number + " " + now);
                }
            }
        }
    }

    /** From 1.7.10's own table: 900, 2400 and 450 ticks of poison, a quarter less when thrown. */
    @Test
    void theLengths() {
        int[][] poison = {{8196, 900, 0}, {8260, 2400, 0}, {8228, 450, 1}, {8292, 1200, 1}, {16388, 676, 0}, {16452, 1801, 0}, {16420, 338, 1}};
        for (int[] row : poison) {
            var effect = (legacyconnector.v1_7_10.net.minecraft.potion.PotionEffect) PotionHelper.getPotionEffects(row[0], false).get(0);
            assertEquals(row[1], effect.getDuration(), "" + row[0]);
            assertEquals(row[2], effect.getAmplifier(), "" + row[0]);
            assertEquals(row[0] >= 16384, effect.toString().contains("Splash"), "" + row[0]);
        }
    }

    @Test
    void theGamesOwnPotions() {
        var poison = PotionContents.createItemStack(net.minecraft.world.item.Items.SPLASH_POTION, Potions.POISON);
        assertEquals(16388, Brewing1710.valueOf(poison));
        // a number a save or a mod still has with both bits is the same potion
        assertTrue(Brewing1710.stackOf(24580).get(DataComponents.POTION_CONTENTS).is(Potions.POISON));
        assertTrue(Brewing1710.stackOf(16384).get(DataComponents.POTION_CONTENTS).is(Potions.MUNDANE));
        assertTrue(Brewing1710.stackOf(0).get(DataComponents.POTION_CONTENTS).is(Potions.WATER));
        // splash water, which 1.7.10 did not have, is not told by its number alone, so its contents are kept beside it
        var water = PotionContents.createItemStack(net.minecraft.world.item.Items.SPLASH_POTION, Potions.WATER);
        assertFalse(ComponentCarrier.expressedByDamage(water, water.get(DataComponents.POTION_CONTENTS)));
    }
}
