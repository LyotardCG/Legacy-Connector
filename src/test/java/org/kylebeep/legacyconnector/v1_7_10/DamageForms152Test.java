package org.kylebeep.legacyconnector.v1_7_10;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Forge 1.5.2's deprecated damage forms read the stack's own damage, whatever item they are asked on. */
class DamageForms152Test {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @Test
    void theyReadTheStack() {
        ItemStack stack = new ItemStack(new Item(), 1, 5);
        Item other = new Item();
        assertEquals(5, other.getItemDamageFromStack(stack));
        assertEquals(5, other.getItemDamageFromStackForDisplay(stack));
        assertTrue(other.isItemStackDamaged(stack));
        assertEquals(other.getMaxDamage(), other.getItemMaxDamageFromStack(stack));
        other.setItemDamageForStack(stack, -3);
        assertEquals(0, other.getItemDamageFromStack(stack));
        assertFalse(other.isItemStackDamaged(stack));
    }
}
