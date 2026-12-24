package org.kylepitcock.legacyconnector.v1_12_2.bridge;

import legacyconnector.v1_12_2.net.minecraft.item.Item;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ItemBridge1122SubtypeTest {
    @Test
    void failedSubtypeCallbackDoesNotAbortRegistrationAndIsRetried() {
        class DeferredItem extends Item {
            boolean ready;
            @Override public boolean getHasSubtypes() {
                if (!ready) throw new IllegalStateException("dependency not ready");
                return true;
            }
        }
        DeferredItem item = new DeferredItem();
        assertFalse(ItemBridge1122.hasSubtypes(item));
        assertEquals(java.util.List.of(0), ItemBridge1122.metas(item));
        item.ready = true;
        assertTrue(ItemBridge1122.hasSubtypes(item));
    }

    @Test
    void failedItemPropertyCallbacksUseStoredLegacyDefaults() {
        Item item = new Item() {
            @Override public int getMaxDamage() { throw new IllegalStateException("dependency not ready"); }
            @Override public boolean isDamageable() { throw new IllegalStateException("dependency not ready"); }
            @Override public int getItemStackLimit() { throw new IllegalStateException("dependency not ready"); }
        };
        item.setMaxDamage(37).setMaxStackSize(16);
        assertEquals(37, ItemBridge1122.maxDamage(item));
        assertTrue(ItemBridge1122.damageable(item));
        assertEquals(16, ItemBridge1122.stackLimit(item));
        assertEquals(java.util.List.of(0), ItemBridge1122.metas(item));
    }

    @Test
    void stackDurabilityIsADamageableItemWithoutSubtypesOrFixedMaximum() {
        // Tinkers' tools: damageable, maximum from the stack's stats (getMaxDamage() 0), no subtypes
        Item tool = new Item() {
            @Override public boolean isDamageable() { return true; }
        };
        assertTrue(ItemBridge1122.stackDurability(tool));
        // a fixed maximum: the modern item has durability itself
        assertFalse(ItemBridge1122.stackDurability(new Item().setMaxDamage(250)));
        // CoFH's multi-tier items claim isDamageable for the charge bar, but their metadata is the tier (#311)
        Item tiers = new Item() {
            @Override public boolean isDamageable() { return true; }
        };
        tiers.setHasSubtypes(true);
        assertFalse(ItemBridge1122.stackDurability(tiers));
        // a plain item, and an item whose answer fails
        assertFalse(ItemBridge1122.stackDurability(new Item()));
        assertFalse(ItemBridge1122.stackDurability(new Item() {
            @Override public boolean isDamageable() { throw new IllegalStateException("dependency not ready"); }
        }));
    }
}
