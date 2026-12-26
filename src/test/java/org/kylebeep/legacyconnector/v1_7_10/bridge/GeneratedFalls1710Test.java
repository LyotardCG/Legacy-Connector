package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.BlockDragonEgg;
import legacyconnector.v1_7_10.net.minecraft.block.BlockSand;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.GenRegionForTests;
import org.kylebeep.legacyconnector.v1_7_10.adapter.LegacyBlockAdapter;

/** 1.7.10's sand scheduled its fall when it was written, in world generation too: a generator's ore made of it came down from the air. */
class GeneratedFalls1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
    }

    /** An ore in gravel that takes everything from the game's sand, its {@code onBlockAdded} too. */
    static class OreSand extends BlockSand {
    }

    static class SlowSand extends BlockSand {
        @Override
        public int tickRate(World world) {
            return 7;
        }
    }

    static class MyEgg extends BlockDragonEgg {
    }

    static class Rock extends Block {
        Rock() {
            super(Material.rock);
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
    void aModsSandSetIntoTheAirWillFall() {
        assertTrue(world.setBlock(3, 70, 5, hosted(new OreSand()), 0, 2));
        assertEquals(List.of("3 70 5 itself 2"), region.ticks);
    }

    @Test
    void aVeinIsAskedBlockByBlockAndOnlyOnce() {
        var ore = hosted(new OreSand());
        for (int round = 0; round < 2; round++) for (int y = 70; y < 73; y++) world.setBlock(3, y, 5, ore, 0, 2);
        assertEquals(List.of("3 70 5 itself 2", "3 71 5 itself 2", "3 72 5 itself 2"), region.ticks, "the block already there is no placement");
    }

    @Test
    void theBlocksOwnDelayCounts() {
        world.setBlock(3, 70, 5, hosted(new SlowSand()), 0, 2);
        world.setBlock(4, 70, 5, hosted(new MyEgg()), 0, 2);
        assertEquals(List.of("3 70 5 itself 7", "4 70 5 itself 5"), region.ticks);
    }

    @Test
    void theGamesOwnSandGravelAnvilAndEggToo() {
        world.setBlock(3, 70, 5, Blocks.sand, 0, 2);
        world.setBlock(4, 70, 5, Blocks.gravel, 0, 2);
        world.setBlock(5, 70, 5, Blocks.anvil, 0, 2);
        world.setBlock(6, 70, 5, Blocks.dragon_egg, 0, 2);
        assertEquals(List.of("3 70 5 itself 2", "4 70 5 itself 2", "5 70 5 itself 2", "6 70 5 itself 5"), region.ticks);
    }

    @Test
    void whatDoesNotFallAsksForNothing() {
        world.setBlock(3, 70, 5, hosted(new Rock()), 0, 2);
        world.setBlock(4, 70, 5, Blocks.stone, 0, 2);
        assertEquals(List.of(), region.ticks);
    }

    /** A write that waited for its chunk is placed by another path. */
    @Test
    void aWriteThatWaitedFallsAsWell() throws Exception {
        var place = DeferredGenWrites.class.getDeclaredMethod("placeInRegion", net.minecraft.world.level.WorldGenLevel.class, net.minecraft.core.BlockPos.class,
                net.minecraft.world.level.block.state.BlockState.class, boolean.class, boolean.class);
        place.setAccessible(true);
        var ore = hosted(new OreSand());
        place.invoke(null, region, new net.minecraft.core.BlockPos(3, 70, 5), BlockBridge.toModern(ore, 0), false, false);
        place.invoke(null, region, new net.minecraft.core.BlockPos(4, 70, 5), BlockBridge.toModern(Blocks.sand, 0), false, false);
        assertEquals(List.of("3 70 5 itself 2", "4 70 5 itself 2"), region.ticks);
    }
}
