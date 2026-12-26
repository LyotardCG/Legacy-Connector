package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.enchantment.Enchantment;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.EnchantmentWorld;

/** Forge 1.7.10 {@code ItemStack.attemptDamageItem}: Unbreaking is asked for each point of wear, with {@code EnchantmentDurability.negateDamage}'s chances. */
class Wear1710Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        EnchantmentRules1710Test.bootstrap();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @BeforeEach
    void enterWorld() {
        new EnchantmentWorld("minecraft:unbreaking").join();
    }

    @AfterEach
    void leaveWorld() {
        EnchantmentWorld.leave();
    }

    private static ItemStack unbreaking(Item item, int level) {
        ItemStack stack = new ItemStack(item, 1, 0);
        if (level > 0) stack.addEnchantment(Enchantment.unbreaking, level);
        return stack;
    }

    /** The points of {@code amount} the 1.7.10 code lets through with this random. */
    private static int taken(int amount, int level, boolean armour, Random random) {
        int taken = 0;
        for (int i = 0; i < amount; i++) {
            boolean spared = !(armour && random.nextFloat() < 0.6F) && random.nextInt(level + 1) > 0;
            if (!spared) taken++;
        }
        return taken;
    }

    @Test
    void eachPointIsAskedFor() {
        for (int level = 1; level <= 3; level++) {
            ItemStack sword = unbreaking(Items.diamond_sword, level);
            assertFalse(sword.attemptDamageItem(300, new Random(level)));
            assertEquals(taken(300, level, false, new Random(level)), sword.getItemDamage());
            ItemStack helmet = unbreaking(Items.diamond_helmet, level);
            assertFalse(helmet.attemptDamageItem(200, new Random(level)));
            assertEquals(taken(200, level, true, new Random(level)), helmet.getItemDamage());
        }
    }

    @Test
    void withoutUnbreakingEveryPointCounts() {
        ItemStack sword = unbreaking(Items.diamond_sword, 0);
        assertFalse(sword.attemptDamageItem(300, new Random(1)));
        assertEquals(300, sword.getItemDamage());
    }

    @Test
    void aHugeAmountBreaksAndANegativeOneRepairs() {
        assertTimeoutPreemptively(Duration.ofSeconds(20), () -> assertTrue(unbreaking(Items.diamond_sword, 3).attemptDamageItem(Integer.MAX_VALUE, new Random(1))));
        ItemStack sword = unbreaking(Items.diamond_sword, 3);
        sword.setItemDamage(50);
        assertFalse(sword.attemptDamageItem(-20, new Random(1)));
        assertEquals(30, sword.getItemDamage());
    }

    @Test
    void theItemBreaksAfterItsLastPoint() {
        ItemStack sword = unbreaking(Items.diamond_sword, 0);
        assertFalse(sword.attemptDamageItem(sword.getMaxDamage(), new Random(1)));
        assertTrue(sword.attemptDamageItem(1, new Random(1)));
    }

    @Test
    void aUsedUpStackStillGivesTheItemItWas() {
        ItemStack bow = unbreaking(Items.bow, 1);
        net.minecraft.world.item.Item modern = bow.mcc$modern().getItem();
        ItemStack usedUp = ItemStack.mcc$emptied(bow.mcc$modern());
        assertEquals(0, usedUp.mcc$count());
        assertEquals(modern, usedUp.mcc$asOne().getItem());
        assertEquals(0, usedUp.mcc$count());
    }
}
