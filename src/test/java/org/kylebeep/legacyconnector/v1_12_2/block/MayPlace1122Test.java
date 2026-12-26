package org.kylebeep.legacyconnector.v1_12_2.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayerMP;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.adapter.BlockItemsForTests;
import org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122PlainBlock;
import org.kylebeep.legacyconnector.v1_12_2.bridge.WorldBridge1122;
import testmod1122.OneSided1122;

/** {@code World.mayPlace} as 1.12.2's bytecode has it: the blocks answer themselves. */
class MayPlace1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
    }

    private static net.minecraft.world.level.block.state.BlockState hosted(Block legacy, String name) {
        legacy.setRegistryName(new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation("mayplace", name));
        var modern = new Legacy1122PlainBlock(legacy, net.minecraft.world.level.block.state.BlockBehaviour.Properties.of());
        legacy.mcc$modern = modern;
        return modern.defaultBlockState();
    }

    /** The block that is there answers, not its material: for {@code World.mayPlace} and for the click with an item. */
    @Test
    void theBlockThatIsThereSaysWhetherItGivesWay() throws ReflectiveOperationException {
        var level = BlocksLevel.of(Map.of(
                new net.minecraft.core.BlockPos(0, 64, 0), hosted(new OneSided1122.Gives(Material.ROCK, true), "gives"),
                new net.minecraft.core.BlockPos(1, 64, 0), hosted(new OneSided1122.Gives(Material.PLANTS, false), "stays"),
                new net.minecraft.core.BlockPos(2, 64, 0), hosted(new OneSided1122.Gives(Material.VINE, false), "stays_vine"))).withServer();
        var world = WorldBridge1122.wrap(level);
        var block = new Block(Material.ROCK);
        var item = new legacyconnector.v1_12_2.net.minecraft.item.ItemBlock(block);
        var player = Allocated.of(EntityPlayerMP.class);
        for (int x = 0; x < 3; x++) {
            assertEquals(x == 0, world.mayPlace(block, new BlockPos(x, 64, 0), true, EnumFacing.UP, player), "mayPlace " + x);
            assertEquals(x == 0, BlockItemsForTests.agrees(item, level, new net.minecraft.core.BlockPos(x, 64, 0)), "item " + x);
        }
    }

    /** What came after 1.12.2 has only a guessed material here: the game's own word counts. */
    @Test
    void aBlockThatCameLaterGivesWayAsTheGameSays() throws ReflectiveOperationException {
        var gives = java.util.List.of(net.minecraft.world.level.block.Blocks.SEAGRASS, net.minecraft.world.level.block.Blocks.CRIMSON_ROOTS,
                net.minecraft.world.level.block.Blocks.NETHER_SPROUTS, net.minecraft.world.level.block.Blocks.HANGING_ROOTS, net.minecraft.world.level.block.Blocks.GLOW_LICHEN);
        var stays = java.util.List.of(net.minecraft.world.level.block.Blocks.BARREL, net.minecraft.world.level.block.Blocks.AZALEA, net.minecraft.world.level.block.Blocks.WITHER_ROSE);
        var there = new java.util.ArrayList<>(gives);
        there.addAll(stays);
        var states = new java.util.HashMap<net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState>();
        for (int x = 0; x < there.size(); x++) states.put(new net.minecraft.core.BlockPos(x, 64, 0), there.get(x).defaultBlockState());
        var level = BlocksLevel.of(states).withServer();
        var world = WorldBridge1122.wrap(level);
        var block = new Block(Material.ROCK);
        var item = new legacyconnector.v1_12_2.net.minecraft.item.ItemBlock(block);
        var player = Allocated.of(EntityPlayerMP.class);
        for (int x = 0; x < there.size(); x++) {
            boolean way = x < gives.size();
            assertEquals(way, block.canPlaceBlockAt(world, new BlockPos(x, 64, 0)), "canPlaceBlockAt " + there.get(x));
            assertEquals(way, world.mayPlace(block, new BlockPos(x, 64, 0), true, EnumFacing.UP, player), "mayPlace " + there.get(x));
            assertEquals(way, BlockItemsForTests.agrees(item, level, new net.minecraft.core.BlockPos(x, 64, 0)), "item " + there.get(x));
        }
    }

    @Test
    void theBlocksAreAsked() throws ReflectiveOperationException {
        var world = WorldBridge1122.wrap(BlocksLevel.of(Map.of(
                new net.minecraft.core.BlockPos(1, 64, 0), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),
                new net.minecraft.core.BlockPos(2, 64, 0), net.minecraft.world.level.block.Blocks.REPEATER.defaultBlockState())).withServer());
        var air = new BlockPos(0, 64, 0);
        var stone = new BlockPos(1, 64, 0);
        var repeater = new BlockPos(2, 64, 0);
        var block = new OneSided1122();
        var player = Allocated.of(EntityPlayerMP.class); // for a player the event comes from elsewhere
        assertTrue(world.mayPlace(block, air, true, EnumFacing.UP, player));
        assertFalse(world.mayPlace(block, air, true, EnumFacing.NORTH, player), "not on a wall");
        assertFalse(world.mayPlace(block, stone, true, EnumFacing.UP, player));
        assertFalse(world.mayPlace(Blocks.STONE, repeater, true, EnumFacing.UP, player));
        assertTrue(world.mayPlace(Blocks.ANVIL, repeater, true, EnumFacing.UP, player), "an anvil falls onto redstone parts");
        assertFalse(world.mayPlace(Blocks.ANVIL, stone, true, EnumFacing.UP, player));
    }

    /** A click with the item of a block that says nothing itself takes the game's own way to place, and the block is asked there too. */
    @Test
    void aSaplingGoesOntoGrassAndNotOntoStone() throws ReflectiveOperationException {
        var level = BlocksLevel.of(Map.of(
                new net.minecraft.core.BlockPos(0, 63, 0), net.minecraft.world.level.block.Blocks.SMOOTH_STONE.defaultBlockState(),
                new net.minecraft.core.BlockPos(1, 63, 0), net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState())).withServer();
        var item = new legacyconnector.v1_12_2.net.minecraft.item.ItemBlock(new OneSided1122.Sapling());
        var player = Allocated.of(EntityPlayerMP.class);
        var world = WorldBridge1122.wrap(level);
        assertFalse(item.canPlaceBlockOnSide(world, new BlockPos(0, 63, 0), EnumFacing.UP, player, null), "on stone");
        assertTrue(item.canPlaceBlockOnSide(world, new BlockPos(1, 63, 0), EnumFacing.UP, player, null), "on grass");
        assertFalse(org.kylebeep.legacyconnector.v1_12_2.adapter.BlockItemsForTests.agrees(item, level, new net.minecraft.core.BlockPos(0, 64, 0)));
        assertTrue(org.kylebeep.legacyconnector.v1_12_2.adapter.BlockItemsForTests.agrees(item, level, new net.minecraft.core.BlockPos(1, 64, 0)));
    }
}
