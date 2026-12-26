package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** The rest of a pickup after the mods were asked, as read in {@code EntityItem.onCollideWithPlayer} of the patched 1.7.10 and 1.12.2. */
class ItemPickupsTest {
    @BeforeAll
    static void boot() throws Exception {
        GameForTests.boot();
    }

    /** Writes down what happens; {@code room} is the space of the inventory. */
    private static final class Fake implements ItemPickups.Ground {
        final StringBuilder log = new StringBuilder();
        ItemStack held;
        int room;
        boolean free = true;

        Fake(int count, int room) {
            held = count == 0 ? ItemStack.EMPTY : new ItemStack(Items.DIRT, count);
            this.room = room;
        }

        @Override
        public boolean free() {
            return free;
        }

        @Override
        public ItemStack held() {
            return held;
        }

        @Override
        public boolean add(ItemStack stack) {
            if (stack.isEmpty()) return false;
            int fits = Math.min(room, stack.getCount());
            log.append("add").append(fits).append(' ');
            stack.shrink(fits);
            return stack.isEmpty(); // a part: the inventory's last pass moves nothing and it answers false
        }

        @Override
        public void tell(ItemStack original) {
            log.append("tell").append(original.getCount() - held.getCount()).append(' ');
        }

        @Override
        public void fly(int count) {
            log.append("fly").append(count).append(' ');
        }

        @Override
        public void remove() {
            log.append("gone ");
        }

        @Override
        public void count(Item item, int count) {
            log.append(item == Items.DIRT ? "stat" : "wrong item").append(count);
        }
    }

    private static final int NEVER_TAKEN = 10;

    private static String rest1710(Fake f, boolean allow) {
        ItemPickups.rest1710(f, allow, new ItemStack(Items.DIRT, NEVER_TAKEN));
        return f.log.toString().trim();
    }

    private static String rest1122(Fake f, boolean allow, ItemStack stack) {
        ItemPickups.rest1122(f, allow, stack, new ItemStack(Items.DIRT, NEVER_TAKEN));
        return f.log.toString().trim();
    }

    @Test
    void allowPutsNothingIntoTheInventory() {
        Fake taken = new Fake(0, 64), left = new Fake(10, 64);
        assertEquals("tell0 fly0 gone stat0", rest1710(taken, true));
        assertEquals("tell0 fly10 stat10", rest1710(left, true), "1.7.10 let the item fly though it stays");
        assertEquals(10, left.held.getCount());
        taken = new Fake(0, 64);
        assertEquals("tell0 fly10 gone stat10", rest1122(taken, true, taken.held));
        left = new Fake(10, 64);
        assertEquals("tell0 stat10", rest1122(left, true, left.held));
        assertEquals(10, left.held.getCount());
        assertEquals(0, ItemStack.EMPTY.getCount());
    }

    @Test
    void aStackUsedUpWithoutAllow() {
        Fake f = new Fake(0, 64);
        assertEquals("tell0 fly0 gone stat0", rest1710(f, false), "1.7.10 counted it as picked up");
        f = new Fake(0, 64);
        assertEquals("", rest1122(f, false, f.held), "1.12.2 left the empty entity to its next tick");
    }

    @Test
    void anotherStackPutIntoTheEntity() {
        Fake f = new Fake(3, 64);
        assertEquals("add3 tell3 fly3 gone stat3", rest1710(f, false), "1.7.10 read the stack after the event");
    }

    @Test
    void aStackAHandlerTookAPartOf() {
        Fake f = new Fake(6, 64);
        assertEquals("add6 tell6 fly10 gone stat10", rest1122(f, false, f.held));
    }

    @Test
    void onlyAPartFindsRoom() {
        assertEquals("add4", rest1710(new Fake(10, 4), false), "1.7.10 told nobody");
        Fake f = new Fake(10, 4);
        assertEquals("add4 tell4 stat10", rest1122(f, false, f.held));
        f = new Fake(10, 0);
        assertEquals("add0", rest1122(f, false, f.held));
    }

    @Test
    void aDelayOrAnOwnerStopsAlsoWhatAModTook() {
        for (boolean allow : new boolean[] {true, false}) {
            Fake f = new Fake(10, 64);
            f.free = false;
            assertEquals("", rest1710(f, allow));
            assertEquals("", rest1122(f, allow, f.held));
        }
    }
}
