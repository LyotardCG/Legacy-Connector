package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockFaceShape;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.BlockFluidClassic;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.Fluid;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** Forge 1.12.2's answers for fluids and for the harvest tools of vanilla blocks. */
class ForgeFluidRules1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static Fluid fluid(String name) {
        return new Fluid(name, new ResourceLocation("test", "still"), new ResourceLocation("test", "flow"));
    }

    @Test
    void aFluidOfTheWaterMaterialVaporizes() {
        var brine = fluid("brine");
        assertFalse(brine.doesVaporize(null), "no block yet");
        new BlockFluidClassic(brine, Material.WATER);
        assertTrue(brine.doesVaporize(null));
        var slag = fluid("slag");
        new BlockFluidClassic(slag, Material.LAVA);
        assertFalse(slag.doesVaporize(null));
    }

    @Test
    void aFluidBlockDropsNothingAndHoldsNothing() {
        var block = new BlockFluidClassic(fluid("ink"), Material.WATER);
        assertTrue(block.isPassable(null, null));
        assertEquals(0, block.quantityDropped(new Random()));
        assertSame(Items.AIR, block.getItemDropped(block.getDefaultState(), new Random(), 0));
        assertEquals(BlockFaceShape.UNDEFINED, block.getBlockFaceShape(null, block.getDefaultState(), null, EnumFacing.UP));
    }

    @Test
    void vanillaBlocksNameForgesTools() {
        assertEquals("pickaxe", Blocks.STONE.getHarvestTool(Blocks.STONE.getDefaultState()));
        assertEquals(0, Blocks.STONE.getHarvestLevel(Blocks.STONE.getDefaultState()));
        assertEquals(3, Blocks.OBSIDIAN.getHarvestLevel(Blocks.OBSIDIAN.getDefaultState()));
        assertEquals(2, Blocks.DIAMOND_ORE.getHarvestLevel(Blocks.DIAMOND_ORE.getDefaultState()));
        assertEquals("shovel", Blocks.DIRT.getHarvestTool(Blocks.DIRT.getDefaultState()));
        assertEquals("axe", Blocks.PLANKS.getHarvestTool(Blocks.PLANKS.getDefaultState()));
        assertNull(Blocks.STONEBRICK.getHarvestTool(Blocks.STONEBRICK.getDefaultState()));
        assertEquals(-1, Blocks.STONEBRICK.getHarvestLevel(Blocks.STONEBRICK.getDefaultState()));
    }
}
