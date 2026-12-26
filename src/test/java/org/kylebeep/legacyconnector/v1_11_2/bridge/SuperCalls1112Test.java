package org.kylebeep.legacyconnector.v1_11_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.NonNullList;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import testmod1122.OldCrop;

/** {@code super.getDrops} and {@code super.getSubBlocks} of an older mod's block: what the game's class above it does, not only what every block does. */
class SuperCalls1112Test {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    @Test
    void aRipeCropDropsItsSeedsBesidesTheModsOwn() {
        OldCrop crop = new OldCrop();
        int seeds = 0, wheat = 0, sticks = 0;
        for (int i = 0; i < 200; i++) {
            NonNullList<ItemStack> drops = NonNullList.create();
            crop.getDrops(drops, null, null, crop.withAge(7), 0);
            for (ItemStack s : drops) {
                if (s.getItem() == Items.WHEAT_SEEDS) seeds++;
                else if (s.getItem() == Items.WHEAT) wheat++;
                else if (s.getItem() == Items.STICK) sticks++;
            }
        }
        assertEquals(200, sticks);
        assertEquals(200, wheat);
        assertTrue(seeds > 200 && seeds < 500, "about 1.7 a crop: " + seeds);
    }

    @Test
    void theSubtypesOfTheGamesPlantAreListed() {
        OldCrop.Grass grass = new OldCrop.Grass();
        NonNullList<ItemStack> list = NonNullList.create();
        grass.getSubBlocks(null, list);
        assertEquals(java.util.List.of(1, 2, 7), list.stream().map(ItemStack::getMetadata).toList());
    }
}
