package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.BlockFire;
import legacyconnector.v1_12_2.net.minecraft.block.BlockTorch;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.GenRegionForTests;
import org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122PlainBlock;

/** 1.12.2's chunk ran {@code onBlockAdded} for every block a generator wrote; a mod's block that only inherits the method of the game's class gets it too. */
class GeneratedAdded1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
    }

    static class MyFire extends BlockFire {
        @Override
        public int tickRate(World world) {
            return 1000; // the game adds up to nine
        }
    }

    static class MyTorch extends BlockTorch {
    }

    static class Model extends Block {
        final java.util.List<String> told = new java.util.ArrayList<>();

        Model() {
            super(legacyconnector.v1_12_2.net.minecraft.block.material.Material.ROCK);
        }

        @Override
        public void neighborChanged(legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState state, World world, BlockPos pos, Block block, BlockPos from) {
            told.add("neighbour");
        }

        @Override
        public void onBlockAdded(World world, BlockPos pos, legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState state) {
            told.add("added " + (state.getBlock() == this));
        }
    }

    static class MyStairs extends legacyconnector.v1_12_2.net.minecraft.block.BlockStairs {
        MyStairs(Block of) {
            super(of.getDefaultState());
        }
    }

    private static <T extends Block> T hosted(T block, String name) {
        block.setRegistryName(new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation("generatedadded", name));
        block.mcc$modern = new Legacy1122PlainBlock(block, net.minecraft.world.level.block.state.BlockBehaviour.Properties.of());
        return block;
    }

    private final GenRegionForTests region = region();
    private final World world = WorldBridge1122.wrap(region);

    private static GenRegionForTests region() {
        try {
            return GenRegionForTests.empty();
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    @Test
    void aModsFireOnTheGroundWillBurnOutAndInTheAirGoesOut() {
        var fire = hosted(new MyFire(), "fire");
        world.setBlockState(new BlockPos(3, 69, 5), Blocks.STONE.getDefaultState(), 2);
        world.setBlockState(new BlockPos(3, 70, 5), fire.getDefaultState(), 2);
        world.setBlockState(new BlockPos(8, 70, 5), fire.getDefaultState(), 2);
        assertEquals(1, region.ticks.size(), region.ticks.toString());
        assertTrue(region.ticks.get(0).matches("3 70 5 itself 100\\d"), region.ticks.toString());
        assertTrue(world.isAirBlock(new BlockPos(8, 70, 5)));
    }

    @Test
    void stairsTellTheBlockTheyAreMadeOf() {
        var model = hosted(new Model(), "model");
        world.setBlockState(new BlockPos(3, 70, 5), hosted(new MyStairs(model), "stairs").getDefaultState(), 2);
        world.setBlockState(new BlockPos(4, 70, 5), hosted(new MyStairs(Blocks.STONE), "stone_stairs").getDefaultState(), 2);
        assertEquals(java.util.List.of("neighbour", "added true"), model.told);
    }

    @Test
    void aTorchStaysAtItsWallAndAtTheRimAndFallsWithoutOne() {
        var torch = hosted(new MyTorch(), "torch");
        world.setBlockState(new BlockPos(2, 70, 5), Blocks.STONE.getDefaultState(), 2);
        for (int x : new int[] {3, 8, 31}) {
            world.setBlockState(new BlockPos(x, 70, 5), torch.getDefaultState().withProperty(BlockTorch.FACING, x == 31 ? EnumFacing.WEST : EnumFacing.EAST), 2);
        }
        assertEquals(torch, world.getBlockState(new BlockPos(3, 70, 5)).getBlock());
        assertTrue(world.isAirBlock(new BlockPos(8, 70, 5)));
        assertEquals(torch, world.getBlockState(new BlockPos(31, 70, 5)).getBlock());
    }
}
