package org.kylebeep.legacyconnector.v1_7_10.bridge;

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

    /** A mod names its deepslate ores' textures "deepslate_" + the vanilla ore's texture name. */
    @Test
    void texturesHaveTheNamesTheBlocksWereRegisteredWith() {
        assertEquals("iron_ore", VanillaObjects1710.texture("minecraft:iron_ore"));
        assertEquals("redstone_ore", VanillaObjects1710.texture("lit_redstone_ore"));
        assertEquals("brick", VanillaObjects1710.texture("minecraft:brick_block"));
        assertNull(VanillaObjects1710.texture("minecraft:oak_stairs"));
        assertEquals("minecraft:barrel", VanillaObjects1710.texture("minecraft:barrel"), "1.7.10 had no such block");
    }

    @Test
    void doubleSlabsAreFull() {
        assertTrue(BlockSlab.mcc$vanillaDouble("minecraft:double_stone_slab"));
        assertTrue(BlockSlab.mcc$vanillaDouble("double_wooden_slab"));
        assertFalse(BlockSlab.mcc$vanillaDouble("minecraft:stone_slab"));
        assertFalse(BlockSlab.mcc$vanillaDouble("wooden_slab"));
    }

    /** A mod's sandstone fills the fields of the class it extends, under their old names, and leaves the choice of the picture to it. */
    @org.junit.jupiter.api.Test
    void sandstoneKeepsItsPicturesUnderTheOldNames() throws ReflectiveOperationException {
        org.kylebeep.legacyconnector.GameForTests.boot();
        var type = legacyconnector.v1_7_10.net.minecraft.block.BlockSandStone.class;
        var block = new legacyconnector.v1_7_10.net.minecraft.block.BlockSandStone() {};
        var icons = new legacyconnector.v1_7_10.net.minecraft.util.IIcon[5];
        for (int i = 0; i < icons.length; i++) icons[i] = org.kylebeep.legacyconnector.Allocated.of(legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.TextureAtlasSprite.class);
        org.kylebeep.legacyconnector.Allocated.set(block, type, "field_150158_M", new legacyconnector.v1_7_10.net.minecraft.util.IIcon[] {icons[0], icons[1], icons[2]});
        org.kylebeep.legacyconnector.Allocated.set(block, type, "field_150159_N", icons[3]);
        org.kylebeep.legacyconnector.Allocated.set(block, type, "field_150160_O", icons[4]);
        org.junit.jupiter.api.Assertions.assertSame(icons[3], block.getIcon(1, 0));
        org.junit.jupiter.api.Assertions.assertSame(icons[4], block.getIcon(0, 0));
        org.junit.jupiter.api.Assertions.assertSame(icons[3], block.getIcon(0, 2));
        org.junit.jupiter.api.Assertions.assertSame(icons[1], block.getIcon(3, 1));
    }
}
