package org.kylebeep.legacyconnector.v1_10_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityHopper;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_8_9.bridge.Redirects189;
import testmod1122.CountingInventory;
import testmod1122.TagReadingItem;

/** Two members 1.11 removed: a stack that reads its data into itself, and the hopper's insert that did not name a source. */
class StackAndHopper1102Test {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    private static Item stick() {
        return Item.getByNameOrId("minecraft:stick");
    }

    private static NBTTagCompound tag(String key, int value) {
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger(key, value);
        return t;
    }

    private static NBTTagCompound saved(int count, int damage, NBTTagCompound tag) {
        NBTTagCompound t = new NBTTagCompound();
        t.setString("id", "minecraft:stick");
        t.setByte("Count", (byte) count);
        t.setShort("Damage", (short) damage);
        if (tag != null) t.setTag("tag", tag);
        return t;
    }

    @Test
    void anEmptyStackReadsASavedOne() {
        ItemStack stack = new ItemStack((Block) null, 0, 0);
        stack.readFromNBT(saved(5, 3, tag("a", 1)));
        assertSame(stick(), stack.getItem());
        assertEquals(5, stack.getCount());
        assertEquals(3, stack.getItemDamage());
        assertEquals(1, stack.getTagCompound().getInteger("a"));
    }

    @Test
    void dataWithoutATagLeavesTheTag() {
        ItemStack stack = new ItemStack(stick(), 1, 0);
        stack.setTagCompound(tag("a", 1));
        stack.readFromNBT(saved(2, -4, null));
        assertEquals(2, stack.getCount());
        assertEquals(0, stack.getItemDamage());
        assertEquals(1, stack.getTagCompound().getInteger("a"));
    }

    @Test
    void anUnknownItemLeavesTheStackEmpty() {
        NBTTagCompound data = saved(2, 0, tag("a", 1));
        data.setString("id", "readtest:nothing");
        ItemStack stack = new ItemStack(stick(), 1, 0);
        stack.readFromNBT(data);
        assertTrue(stack.isEmpty());
        assertThrows(NullPointerException.class, () -> stack.readFromNBT(null));
    }

    @Test
    void aNumberIsAnItemOnlyFor18() {
        NBTTagCompound data = saved(2, 0, null);
        data.removeTag("id");
        data.setShort("id", (short) Item.getIdFromItem(stick()));
        ItemStack stack = new ItemStack((Block) null, 0, 0);
        stack.readFromNBT(data);
        assertTrue(stack.isEmpty());
        Redirects189.readFromNBT(stack, data);
        assertSame(stick(), stack.getItem());
        assertThrows(NullPointerException.class, () -> Redirects189.readFromNBT(ItemStack.EMPTY, data));
    }

    @Test
    void theItemIsToldOfTheTagItGets() {
        TagReadingItem item = new TagReadingItem();
        ItemStack stack = new ItemStack((Block) null, 0, 0);
        stack.mcc$readFromNBT(saved(1, 0, tag("before", 6)), item);
        assertEquals(1, item.asked);
        assertEquals(6, stack.getTagCompound().getInteger("now"));
        stack.mcc$readFromNBT(saved(1, 0, null), item);
        assertEquals(1, item.asked, "only with a tag");
    }

    @Test
    void anInsertTakesAnEmptySlotThenMerges() {
        CountingInventory chest = new CountingInventory(1);
        ItemStack one = new ItemStack(stick(), 1, 0);
        assertTrue(TileEntityHopper.putStackInInventoryAllSlots(chest, one, EnumFacing.UP).isEmpty());
        assertSame(one, chest.getStackInSlot(0));
        assertEquals(2, chest.marked, "once by the chest itself, once by the insert");
        one.setCount(63);
        ItemStack rest = TileEntityHopper.putStackInInventoryAllSlots(chest, new ItemStack(stick(), 3, 0), null);
        assertEquals(64, chest.getStackInSlot(0).getCount());
        assertEquals(2, rest.getCount());
        assertEquals(3, chest.marked);
    }

    @Test
    void aClosedSlotRefuses() {
        CountingInventory chest = new CountingInventory(2);
        chest.closed = true;
        ItemStack one = new ItemStack(stick(), 1, 0);
        assertSame(one, TileEntityHopper.putStackInInventoryAllSlots(chest, one, EnumFacing.UP));
        assertEquals(0, chest.marked);
    }

    @Test
    void aSidedInventoryTakesItOnThatSidesSlots() {
        CountingInventory chest = new CountingInventory.Sided(3);
        assertTrue(TileEntityHopper.putStackInInventoryAllSlots(chest, new ItemStack(stick(), 1, 0), EnumFacing.UP).isEmpty());
        assertEquals(1, chest.getStackInSlot(2).getCount());
        assertEquals(1, TileEntityHopper.putStackInInventoryAllSlots(chest, new ItemStack(stick(), 1, 0), EnumFacing.DOWN).getCount());
        assertTrue(TileEntityHopper.putStackInInventoryAllSlots(chest, new ItemStack(stick(), 1, 0), null).isEmpty());
        assertEquals(1, chest.getStackInSlot(0).getCount());
    }

    @Test
    void aHopperThatHadItemsWaitsToo() {
        TileEntityHopper hopper = new TileEntityHopper();
        hopper.setInventorySlotContents(0, new ItemStack(stick(), 1, 0));
        TileEntityHopper.putStackInInventoryAllSlots(hopper, new ItemStack(stick(), 1, 0), null);
        assertEquals(2, hopper.getStackInSlot(0).getCount());
        assertEquals(8, hopper.writeToNBT(new NBTTagCompound()).getInteger("TransferCooldown"));
    }

    /** The names of an {@code ItemMultiTexture}'s subtypes, a Guava function up to 1.10.2. */
    @Test
    void aFunctionNamesTheSubtypes() {
        assertEquals("n1", Redirects1102.mapper(s -> "n" + s.getCount()).apply(new ItemStack(stick(), 1, 0)));
    }
}
