package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.BlockFire;
import legacyconnector.v1_7_10.net.minecraft.block.BlockPane;
import legacyconnector.v1_7_10.net.minecraft.block.BlockTNT;
import legacyconnector.v1_7_10.net.minecraft.block.BlockTorch;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.GenRegionForTests;
import org.kylebeep.legacyconnector.v1_7_10.adapter.LegacyBlockAdapter;

/** 1.7.10's chunk ran {@code onBlockAdded} for every block a generator wrote; a mod's block that only inherits the method of the game's class gets it too. */
class GeneratedAdded1710Test {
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

    static class MyTnt extends BlockTNT {
    }

    static class Rock extends Block {
        Rock() {
            super(Material.rock);
        }
    }

    /** Has a method of its own; writing the block that stands there already is no placement. */
    static class MyPane extends BlockPane {
        int added;

        MyPane() {
            super("a", "b", Material.glass, true);
        }

        @Override
        public void onBlockAdded(World world, int x, int y, int z) {
            added++;
        }
    }

    private static <T extends Block> T hosted(T block) {
        block.mcc$modern = LegacyBlockAdapter.create(block).block();
        return block;
    }

    private final GenRegionForTests region = region();
    private final World world = World.mcc$wrap(region);

    private static GenRegionForTests region() {
        try {
            return GenRegionForTests.empty();
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    @Test
    void aModsFireOnTheGroundWillBurnOut() {
        var fire = hosted(new MyFire());
        world.setBlock(3, 69, 5, Blocks.stone, 0, 2);
        world.setBlock(3, 70, 5, fire, 0, 2);
        assertEquals(1, region.ticks.size(), region.ticks.toString());
        assertTrue(region.ticks.get(0).matches("3 70 5 itself 100\\d"), region.ticks.toString());
    }

    @Test
    void aModsFireInTheAirGoesOut() {
        world.setBlock(3, 70, 5, hosted(new MyFire()), 0, 2);
        assertEquals(Blocks.air, world.getBlock(3, 70, 5));
    }

    @Test
    void aTorchWithADirectionStaysAtItsWallAndFallsWithoutOne() {
        var torch = hosted(new MyTorch());
        world.setBlock(3, 69, 5, Blocks.stone, 0, 2);
        world.setBlock(3, 70, 5, torch, 5, 2);
        world.setBlock(8, 70, 5, torch, 5, 2);
        assertEquals(torch, world.getBlock(3, 70, 5));
        assertEquals(Blocks.air, world.getBlock(8, 70, 5));
    }

    /** The last column of the region: the wall beside it is written by a later run. */
    @Test
    void atTheRimNothingIsTakenAwayYet() {
        var torch = hosted(new MyTorch());
        world.setBlock(31, 70, 5, torch, 2, 2);
        assertEquals(torch, world.getBlock(31, 70, 5));
    }

    @Test
    void tntWithoutPowerAndPlainBlocksStayAsTheyAre() {
        var tnt = hosted(new MyTnt());
        world.setBlock(3, 70, 5, tnt, 0, 2);
        world.setBlock(4, 70, 5, hosted(new Rock()), 0, 2);
        assertEquals(tnt, world.getBlock(3, 70, 5));
        assertEquals(List.of(), region.ticks);
    }

    @Test
    void aBlocksOwnMethodRunsOnce() {
        var pane = hosted(new MyPane());
        for (int i = 0; i < 2; i++) world.setBlock(3, 70, 5, pane, 0, 2);
        assertEquals(1, pane.added);
    }
}
