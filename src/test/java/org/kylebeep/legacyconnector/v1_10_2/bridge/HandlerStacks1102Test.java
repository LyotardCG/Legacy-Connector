package org.kylebeep.legacyconnector.v1_10_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraftforge.items.ItemStackHandler;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** {@code ItemStackHandler.stacks} as the array it was up to 1.10.2: empty slots are null, a write reaches the handler. */
class HandlerStacks1102Test {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    private static ItemStack stick() {
        return new ItemStack(Item.getByNameOrId("minecraft:stick"));
    }

    @Test
    void anEmptySlotIsNull() {
        ItemStackHandler h = new ItemStackHandler(3);
        ItemStack stick = stick();
        h.setStackInSlot(1, stick);
        ItemStack[] read = Redirects1102.handlerStacks(h);
        assertEquals(3, read.length);
        assertNull(read[0]);
        assertSame(stick, read[1]);
        assertNull(read[2]);
    }

    @Test
    void anElementWriteReachesTheHandler() {
        ItemStackHandler h = new ItemStackHandler(2);
        ItemStack stick = stick();
        Redirects1102.mcc$storeSlot(Redirects1102.mcc$live$handlerStacks(h), 0, stick);
        assertSame(stick, h.getStackInSlot(0));
        Redirects1102.mcc$storeSlot(Redirects1102.mcc$live$handlerStacks(h), 0, null);
        assertTrue(h.getStackInSlot(0).isEmpty());
    }

    @Test
    void anAssignedArrayBecomesTheSlots() {
        ItemStackHandler h = new ItemStackHandler(1);
        ItemStack stick = stick();
        Redirects1102.setHandlerStacks(h, new ItemStack[] {null, stick, null, null, null});
        assertEquals(5, h.getSlots());
        assertTrue(h.getStackInSlot(0).isEmpty());
        assertSame(stick, h.getStackInSlot(1));
    }

    /** {@code TileEntityFurnace.furnaceItemStacks}, an array up to 1.10.2 too. */
    @Test
    void aWriteToAFurnacesArrayReachesItsSlot() {
        var furnace = new legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityFurnace();
        ItemStack stick = stick();
        assertNull(Redirects1102.furnaceStacks(furnace)[1]);
        Redirects1102.mcc$storeSlot(Redirects1102.mcc$live$furnaceStacks(furnace), 1, stick);
        assertSame(stick, furnace.getStackInSlot(1));
    }
}
