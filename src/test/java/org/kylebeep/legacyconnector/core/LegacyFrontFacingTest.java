package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Set;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Expected values: {@code onBlockAdded} of BlockFurnace, BlockDispenser and BlockChest in the bytecode of 1.7.10 and 1.12.2. */
class LegacyFrontFacingTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static Direction walls(Direction... solid) {
        return LegacyFrontFacing.fromWalls(Set.of(solid)::contains);
    }

    @Test
    void oldFrontsPointAwayFromTheWall() {
        assertEquals(Direction.SOUTH, walls());
        assertEquals(Direction.SOUTH, walls(Direction.NORTH));
        assertEquals(Direction.NORTH, walls(Direction.SOUTH));
        assertEquals(Direction.EAST, walls(Direction.WEST));
        assertEquals(Direction.WEST, walls(Direction.EAST));
        assertEquals(Direction.EAST, walls(Direction.SOUTH, Direction.WEST), "a corner: the west and east sides are checked last");
        assertEquals(Direction.NORTH, walls(Direction.SOUTH, Direction.WEST, Direction.EAST));
        assertEquals(Direction.SOUTH, walls(Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST));
    }

    @Test
    void theWrittenFacingIsOverwrittenUpTo1710() {
        BlockState furnace = Blocks.FURNACE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST);
        assertEquals(Direction.SOUTH, LegacyFrontFacing.ignoringWritten(furnace, d -> false).getValue(BlockStateProperties.HORIZONTAL_FACING));
        BlockState up = Blocks.DISPENSER.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP).setValue(BlockStateProperties.TRIGGERED, true);
        BlockState dispenser = LegacyFrontFacing.ignoringWritten(up, d -> d == Direction.EAST);
        assertEquals(Direction.WEST, dispenser.getValue(BlockStateProperties.FACING));
        assertEquals(false, dispenser.getValue(BlockStateProperties.TRIGGERED));
        BlockState chest = Blocks.CHEST.defaultBlockState();
        assertEquals(Direction.EAST, LegacyFrontFacing.ignoringWritten(chest, d -> d == Direction.WEST).getValue(BlockStateProperties.HORIZONTAL_FACING));
        BlockState half = chest.setValue(BlockStateProperties.CHEST_TYPE, ChestType.LEFT);
        assertSame(half, LegacyFrontFacing.ignoringWritten(half, d -> d == Direction.WEST), "a half of a pair keeps its place");
        BlockState other = Blocks.ENDER_CHEST.defaultBlockState();
        assertSame(other, LegacyFrontFacing.ignoringWritten(other, d -> d == Direction.WEST));
    }

    @Test
    void theWrittenFacingStaysSince18UnlessItPointsIntoAWall() {
        BlockState furnace = Blocks.FURNACE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST);
        assertSame(furnace, LegacyFrontFacing.keepingWritten(furnace, d -> d == Direction.NORTH));
        assertEquals(Direction.EAST, LegacyFrontFacing.keepingWritten(furnace, d -> d == Direction.WEST).getValue(BlockStateProperties.HORIZONTAL_FACING));
        assertSame(furnace, LegacyFrontFacing.keepingWritten(furnace, d -> true));
        BlockState down = Blocks.DROPPER.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.DOWN);
        assertSame(down, LegacyFrontFacing.keepingWritten(down, d -> true));
        BlockState chest = Blocks.CHEST.defaultBlockState();
        assertSame(chest, LegacyFrontFacing.keepingWritten(chest, d -> d == Direction.NORTH));
    }

    @Test
    void aPairTurnsFromAWallBehindEitherHalf() {
        assertEquals(Direction.SOUTH, LegacyFrontFacing.ofPair(Direction.EAST, null, d -> false));
        assertEquals(Direction.EAST, LegacyFrontFacing.ofPair(Direction.NORTH, Direction.SOUTH, d -> false));
        assertEquals(Direction.NORTH, LegacyFrontFacing.ofPair(Direction.WEST, Direction.NORTH, d -> false), "the half that stood there");
        assertEquals(Direction.SOUTH, LegacyFrontFacing.ofPair(Direction.WEST, Direction.NORTH, d -> d == Direction.NORTH));
        assertEquals(Direction.NORTH, LegacyFrontFacing.ofPair(Direction.EAST, Direction.SOUTH, d -> d == Direction.SOUTH));
        assertEquals(Direction.WEST, LegacyFrontFacing.ofPair(Direction.SOUTH, null, d -> d == Direction.EAST));
        assertEquals(Direction.NORTH, LegacyFrontFacing.ofPair(Direction.EAST, Direction.NORTH, d -> true));
    }

    /** A write that waited for its chunk, against the blocks that stand there when it is placed. */
    @Test
    void waitingWritesReadTheWallsWhenTheyArePlaced() {
        var pos = new net.minecraft.core.BlockPos(0, 64, 0);
        var blocks = new java.util.HashMap<net.minecraft.core.BlockPos, BlockState>();
        blocks.put(pos.west(), Blocks.STONE.defaultBlockState());
        blocks.put(pos.below(), Blocks.STONE.defaultBlockState());
        var level = (net.minecraft.world.level.LevelReader) java.lang.reflect.Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] {net.minecraft.world.level.LevelReader.class}, (proxy, method, args) -> switch (method.getName()) {
                    case "getBlockState" -> blocks.getOrDefault(args[0], Blocks.AIR.defaultBlockState());
                    case "hasChunkAt" -> true;
                    default -> method.isDefault() ? java.lang.reflect.InvocationHandler.invokeDefault(proxy, method, args) : null;
                });
        BlockState furnace = Blocks.FURNACE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST);
        assertEquals(Direction.EAST, LegacyFrontFacing.settle(level, pos, furnace, true).getValue(BlockStateProperties.HORIZONTAL_FACING));
        assertEquals(Direction.EAST, LegacyFrontFacing.settle(level, pos, furnace, false).getValue(BlockStateProperties.HORIZONTAL_FACING));
        BlockState along = furnace.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
        assertEquals(Direction.EAST, LegacyFrontFacing.settle(level, pos, along, true).getValue(BlockStateProperties.HORIZONTAL_FACING));
        assertSame(along, LegacyFrontFacing.settle(level, pos, along, false));
        BlockState torch = Blocks.TORCH.defaultBlockState();
        assertEquals(Blocks.WALL_TORCH, LegacyTorchSupport.settle(level, pos, torch, true).getBlock(), "metadata 0 takes the wall, not the floor");
        assertSame(torch, LegacyTorchSupport.settle(level, pos, torch, false), "written as standing");
    }
}
