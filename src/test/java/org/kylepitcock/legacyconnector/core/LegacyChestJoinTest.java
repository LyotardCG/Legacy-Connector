package org.kylepitcock.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class LegacyChestJoinTest {
    @BeforeAll static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static BlockState chest(Direction facing) {
        return Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing);
    }

    @Test void twoNorthFacingChestsAlongXPairLikeVanilla() {
        var world = new HashMap<BlockPos, BlockState>();
        var west = new BlockPos(10, 70, 5);
        var east = west.east();
        world.put(west, chest(Direction.NORTH));
        var joined = LegacyChestJoin.join(east, chest(Direction.NORTH), world::get);
        assertNotNull(joined);
        // north facing: the clockwise side is east, so the WEST chest (its partner stands east of it) is LEFT and the east one RIGHT
        assertEquals(ChestType.RIGHT, joined.self().getValue(ChestBlock.TYPE));
        assertEquals(west, joined.partnerPos());
        assertEquals(ChestType.LEFT, joined.partner().getValue(ChestBlock.TYPE));
        assertEquals(Direction.NORTH, joined.self().getValue(ChestBlock.FACING));
        // the pair is what vanilla recognises: each one's connected direction points at the other
        assertEquals(west, east.relative(ChestBlock.getConnectedDirection(joined.self())));
        assertEquals(east, west.relative(ChestBlock.getConnectedDirection(joined.partner())));
    }

    @Test void placingTheWestOneSecondGivesTheMirrorImage() {
        var world = new HashMap<BlockPos, BlockState>();
        var west = new BlockPos(0, 70, 0);
        var east = west.east();
        world.put(east, chest(Direction.NORTH));
        var joined = LegacyChestJoin.join(west, chest(Direction.NORTH), world::get);
        assertEquals(ChestType.LEFT, joined.self().getValue(ChestBlock.TYPE));
        assertEquals(ChestType.RIGHT, joined.partner().getValue(ChestBlock.TYPE));
    }

    @Test void chestsAlongZTakeAFacingPerpendicularToTheJoin() {
        var world = new HashMap<BlockPos, BlockState>();
        var a = new BlockPos(0, 70, 0);
        var b = a.south();
        world.put(a, chest(Direction.NORTH)); // facing along the join: not valid for a pair
        var joined = LegacyChestJoin.join(b, chest(Direction.NORTH), world::get);
        assertNotNull(joined);
        assertEquals(Direction.WEST, joined.self().getValue(ChestBlock.FACING));
        assertEquals(Direction.WEST, joined.partner().getValue(ChestBlock.FACING));
        assertEquals(a, b.relative(ChestBlock.getConnectedDirection(joined.self())));
        assertEquals(b, a.relative(ChestBlock.getConnectedDirection(joined.partner())));
    }

    @Test void theExistingChestsFacingWins() {
        var world = new HashMap<BlockPos, BlockState>();
        var a = new BlockPos(0, 70, 0);
        world.put(a, chest(Direction.SOUTH));
        var joined = LegacyChestJoin.join(a.east(), chest(Direction.NORTH), world::get);
        assertEquals(Direction.SOUTH, joined.self().getValue(ChestBlock.FACING));
        assertEquals(Direction.SOUTH, joined.partner().getValue(ChestBlock.FACING));
    }

    @Test void neverPairsWithAChestThatIsAlreadyPaired() {
        var world = new HashMap<BlockPos, BlockState>();
        var a = new BlockPos(0, 70, 0);
        world.put(a, chest(Direction.NORTH).setValue(ChestBlock.TYPE, ChestType.LEFT));
        world.put(a.east(), chest(Direction.NORTH).setValue(ChestBlock.TYPE, ChestType.RIGHT));
        assertNull(LegacyChestJoin.join(a.east(2), chest(Direction.NORTH), world::get));
    }

    @Test void neverMakesATriple() {
        var world = new HashMap<BlockPos, BlockState>();
        var a = new BlockPos(0, 70, 0);
        world.put(a, chest(Direction.NORTH));
        world.put(a.east(2), chest(Direction.NORTH));
        // a chest between two lone ones would be the middle of three
        assertNull(LegacyChestJoin.join(a.east(), chest(Direction.NORTH), world::get));
        // a chest whose only neighbour already has another neighbour is the end of three
        var world2 = new HashMap<BlockPos, BlockState>();
        world2.put(a, chest(Direction.NORTH));
        world2.put(a.east(), chest(Direction.NORTH));
        assertNull(LegacyChestJoin.join(a.east(2), chest(Direction.NORTH), world2::get));
    }

    @Test void differentChestBlocksDoNotPair() {
        var world = new HashMap<BlockPos, BlockState>();
        var a = new BlockPos(0, 70, 0);
        world.put(a, Blocks.TRAPPED_CHEST.defaultBlockState());
        assertNull(LegacyChestJoin.join(a.east(), chest(Direction.NORTH), world::get));
        var trapped = Blocks.TRAPPED_CHEST.defaultBlockState();
        assertNotNull(LegacyChestJoin.join(a.east(), trapped, world::get));
    }

    @Test void anUnreadableNeighbourIsNoChest() {
        assertNull(LegacyChestJoin.join(new BlockPos(0, 70, 0), chest(Direction.NORTH), p -> null));
        assertNull(LegacyChestJoin.join(new BlockPos(0, 70, 0), Blocks.STONE.defaultBlockState(), p -> null));
    }

    @Test void reorientTurnsBothHalvesOrKeepsThePair() {
        var a = new BlockPos(0, 70, 0);
        var b = a.east();
        var world = new HashMap<BlockPos, BlockState>();
        world.put(a, chest(Direction.NORTH).setValue(ChestBlock.TYPE, ChestType.LEFT));
        world.put(b, chest(Direction.NORTH).setValue(ChestBlock.TYPE, ChestType.RIGHT));
        // facing south: the clockwise side is west, so the west chest is now RIGHT
        var turned = LegacyChestJoin.reorient(a, world.get(a), Direction.SOUTH, world::get);
        assertEquals(Direction.SOUTH, turned.self().getValue(ChestBlock.FACING));
        assertEquals(ChestType.RIGHT, turned.self().getValue(ChestBlock.TYPE));
        assertEquals(ChestType.LEFT, turned.partner().getValue(ChestBlock.TYPE));
        // facing east is along the join: the pair stays as it is
        var kept = LegacyChestJoin.reorient(a, world.get(a), Direction.EAST, world::get);
        assertEquals(Direction.NORTH, kept.self().getValue(ChestBlock.FACING));
        assertEquals(ChestType.LEFT, kept.self().getValue(ChestBlock.TYPE));
        assertNull(LegacyChestJoin.reorient(a, chest(Direction.NORTH), Direction.SOUTH, world::get));
    }
}
