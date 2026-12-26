package legacyconnector.v1_12_2.net.minecraft.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockFaceShape;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** Where a mod's own ladder or standing sign may be placed. The answers are those of 1.12.2's BlockLadder and BlockStandingSign, read from their bytecode. */
class LadderPlaces1122Test {
    private static final BlockPos AT = new BlockPos(3, 11, 5);

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static class Ladder extends BlockLadder { }

    private static World world(Map<BlockPos, Block> blocks) {
        return new World((LevelAccessor) null) {
            @Override
            public IBlockState getBlockState(BlockPos pos) {
                return blocks.getOrDefault(pos.toImmutable(), Blocks.AIR).getDefaultState();
            }

            @Override
            public BlockState mcc$state(net.minecraft.core.BlockPos p) {
                return (blocks.containsKey(new BlockPos(p.getX(), p.getY(), p.getZ())) ? net.minecraft.world.level.block.Blocks.STONE
                        : net.minecraft.world.level.block.Blocks.AIR).defaultBlockState();
            }
        };
    }

    private static EnumFacing pointed(World world, EnumFacing clicked) {
        return new Ladder().getStateForPlacement(world, AT, clicked, 0, 0, 0, 0, null).getValue(BlockLadder.FACING);
    }

    @Test
    void onTheSideOfABlock() {
        World wall = world(Map.of(AT.west(), Blocks.STONE));
        assertTrue(new Ladder().canPlaceBlockOnSide(wall, AT, EnumFacing.EAST));
        assertEquals(EnumFacing.EAST, pointed(wall, EnumFacing.EAST));
        assertFalse(new Ladder().canPlaceBlockOnSide(world(Map.of()), AT, EnumFacing.EAST));
        assertFalse(new Ladder().canPlaceBlockOnSide(world(Map.of(AT.down(), Blocks.STONE)), AT, EnumFacing.UP));
    }

    /** The player clicks the floor in front of a wall: the original asks the blocks on all four sides, and the ladder goes to the wall. */
    @Test
    void onTheFloorBesideAWall() {
        World corner = world(Map.of(AT.down(), Blocks.STONE, AT.north(), Blocks.STONE));
        assertTrue(new Ladder().canPlaceBlockOnSide(corner, AT, EnumFacing.UP));
        assertEquals(EnumFacing.SOUTH, pointed(corner, EnumFacing.UP));
    }

    @Test
    void whatHoldsNoLadder() {
        for (Block b : List.of(Blocks.GLOWSTONE, Blocks.SEA_LANTERN, Blocks.LEAVES, Blocks.GLASS, Blocks.PISTON, Blocks.REDSTONE_BLOCK, Blocks.OBSERVER)) {
            assertFalse(new Ladder().canPlaceBlockOnSide(world(Map.of(AT.west(), b)), AT, EnumFacing.EAST), b.getRegistryName().toString());
        }
        for (Block b : List.of(Blocks.PUMPKIN, Blocks.CRAFTING_TABLE, Blocks.TNT)) {
            assertTrue(new Ladder().canPlaceBlockOnSide(world(Map.of(AT.west(), b)), AT, EnumFacing.EAST), b.getRegistryName().toString());
        }
    }

    /** A mod's block says itself how solid a face is. */
    @Test
    void aModsBlockAnswersForItself() {
        for (BlockFaceShape shape : BlockFaceShape.values()) {
            Block machine = new Block(legacyconnector.v1_12_2.net.minecraft.block.material.Material.ROCK) {
                @Override
                public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing face) {
                    return shape;
                }
            };
            assertEquals(shape == BlockFaceShape.SOLID, new Ladder().canPlaceBlockOnSide(world(Map.of(AT.west(), machine)), AT, EnumFacing.EAST),
                    shape.toString());
        }
    }

    /** The place itself is asked by the item, the block behind by canPlaceBlockOnSide: BlockLadder has no canPlaceBlockAt of its own. */
    @Test
    void thePlaceNeedsOnlyToBeFree() {
        assertTrue(new Ladder().canPlaceBlockAt(world(Map.of()), AT));
        assertFalse(new Ladder().canPlaceBlockAt(world(Map.of(AT, Blocks.STONE)), AT));
    }

    /** Nothing hangs on a ladder. */
    @Test
    void aLadderHasNoSolidFace() {
        Block ladder = new Ladder();
        for (EnumFacing f : EnumFacing.values()) {
            assertEquals(BlockFaceShape.UNDEFINED, ladder.getBlockFaceShape(world(Map.of()), ladder.getDefaultState(), AT, f));
        }
        assertFalse(Blocks.TORCH.canPlaceBlockAt(world(Map.of(AT.west(), ladder)), AT));
    }

    /** ItemSign looks at the block it stands on; BlockStandingSign itself asks only for a free place without a cactus or the like beside it. */
    @Test
    void aStandingSignAsksForAFreePlace() {
        Block sign = new BlockStandingSign() { };
        assertTrue(sign.canPlaceBlockAt(world(Map.of()), AT));
        assertFalse(sign.canPlaceBlockAt(world(Map.of(AT, Blocks.STONE)), AT));
    }
}
