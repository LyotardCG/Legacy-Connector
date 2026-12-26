package org.kylebeep.legacyconnector.util;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Which replaced held stacks go to the item's own reequip hook although their contents are equal. */
class HeldStackSwapTest {
    private static final class Hosted extends Item implements HeldStackSwap.Hosted {
        private final boolean hook;

        Hosted(boolean hook) {
            super(new Item.Properties());
            this.hook = hook;
        }

        @Override
        public boolean legacyconnector$ownReequipHook() {
            return hook;
        }
    }

    @BeforeAll
    static void bootstrap() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    @Test
    void anEqualStackOfAnItemWithItsOwnHookGoesToTheHook() throws ReflectiveOperationException {
        var registry = OpenItemRegistry.open();
        try {
            Item gun = new Hosted(true), plain = new Hosted(false);
            ItemStack shown = new ItemStack(gun), held = new ItemStack(gun);
            assertTrue(ItemStack.matches(shown, held));
            assertTrue(HeldStackSwap.hookSeesSwap(shown, held));
            assertFalse(HeldStackSwap.hookSeesSwap(held, held), "the same object was not replaced");
            assertFalse(HeldStackSwap.hookSeesSwap(shown, ItemStack.EMPTY));
            assertFalse(HeldStackSwap.hookSeesSwap(new ItemStack(plain), new ItemStack(plain)), "no hook of its own");
        } finally {
            registry.restore();
        }
    }

    @Test
    void modernItemsKeepTheVanillaSwap() {
        assertFalse(HeldStackSwap.hookSeesSwap(new ItemStack(Items.BOW), new ItemStack(Items.BOW)));
    }

    @Test
    void inPlaceJarsBefore116AskedTheHook() {
        assertTrue(HeldStackSwap.hookSawEverySwap("1.15.2"));
        assertTrue(HeldStackSwap.hookSawEverySwap("1.14.4"));
        assertFalse(HeldStackSwap.hookSawEverySwap("1.16.5"));
        assertFalse(HeldStackSwap.hookSawEverySwap("1.20.1"));
        assertFalse(HeldStackSwap.hookSawEverySwap(""));
    }
}
