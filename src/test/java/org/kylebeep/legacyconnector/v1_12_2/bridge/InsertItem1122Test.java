package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraftforge.items.ItemStackHandler;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Forge 1.12.2's {@code ItemStackHandler.insertItem} does not ask {@code isItemValid}: a machine puts its result into its own output slot with it. */
class InsertItem1122Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        EnchantmentRules1122Test.bootstrap();
    }

    @Test
    void anOutputSlotTakesWhatTheMachineInserts() {
        var output = new ItemStackHandler(1) {
            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return false;
            }
        };
        assertTrue(output.insertItem(0, new ItemStack(Items.STICK, 40), false).isEmpty());
        var rest = output.insertItem(0, new ItemStack(Items.STICK, 40), false);
        assertEquals(16, rest.getCount());
        assertEquals(64, output.getStackInSlot(0).getCount());
        var other = new ItemStack(Items.DIAMOND);
        assertSame(other, output.insertItem(0, other, false));
    }
}
