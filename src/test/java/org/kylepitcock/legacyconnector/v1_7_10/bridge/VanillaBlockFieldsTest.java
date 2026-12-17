package org.kylepitcock.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.block.BlockSlab;
import legacyconnector.v1_7_10.net.minecraft.block.BlockStairs;
import org.junit.jupiter.api.Test;

/** What 1.7.10's vanilla block constructors stored, as the vanilla wrappers must store it too (mods read these fields). */
class VanillaBlockFieldsTest {
    private static final String[] STAIRS = {"oak_stairs", "spruce_stairs", "birch_stairs", "jungle_stairs", "acacia_stairs", "dark_oak_stairs",
            "stone_stairs", "brick_stairs", "stone_brick_stairs", "nether_brick_stairs", "sandstone_stairs", "quartz_stairs"};

    @Test
    void everyVanillaStairHasItsModel() {
        for (String stair : STAIRS) assertNotNull(BlockStairs.mcc$vanillaModel(stair), stair);
        assertEquals("planks", BlockStairs.mcc$vanillaModel("minecraft:dark_oak_stairs")[0]);
        assertEquals("5", BlockStairs.mcc$vanillaModel("minecraft:dark_oak_stairs")[1]);
        assertEquals("cobblestone", BlockStairs.mcc$vanillaModel("stone_stairs")[0]);
        assertNull(BlockStairs.mcc$vanillaModel("minecraft:stone"));
    }

    @Test
    void doubleSlabsAreFull() {
        assertTrue(BlockSlab.mcc$vanillaDouble("minecraft:double_stone_slab"));
        assertTrue(BlockSlab.mcc$vanillaDouble("double_wooden_slab"));
        assertFalse(BlockSlab.mcc$vanillaDouble("minecraft:stone_slab"));
        assertFalse(BlockSlab.mcc$vanillaDouble("wooden_slab"));
    }
}
