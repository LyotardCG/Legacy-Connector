package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Random;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** 1.12.2 split the rolled stacks over a container's free slots. */
class LootFill1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void stacksAreSplitAndNothingIsLost() {
        int most = 0;
        for (int seed = 0; seed < 50; seed++) {
            var out = LootFill1122.spread(List.of(new ItemStack(Items.BREAD, 12), new ItemStack(Items.SADDLE), ItemStack.EMPTY), 27, new Random(seed));
            assertEquals(12, out.stream().filter(s -> s.is(Items.BREAD)).mapToInt(ItemStack::getCount).sum());
            assertEquals(1, out.stream().filter(s -> s.is(Items.SADDLE)).count());
            assertTrue(out.stream().noneMatch(ItemStack::isEmpty));
            assertTrue(out.size() > 2, "split");
            most = Math.max(most, out.size());
        }
        assertTrue(most > 4);
    }

    @Test
    void aFullContainerSplitsNothing() {
        assertEquals(1, LootFill1122.spread(List.of(new ItemStack(Items.BREAD, 12)), 0, new Random(1)).size());
    }
}
