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
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** Mods ask Blocks.TORCH where a torch may stand and which way it points (a torch laying cart, a spell). The answers are those of 1.12.2's bytecode. */
class TorchPlaces1122Test {
    private static final BlockPos AT = new BlockPos(3, 11, 5);

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static World world(Map<BlockPos, Block> blocks) {
        return new World((LevelAccessor) null) {
            @Override
            public IBlockState getBlockState(BlockPos pos) {
                return blocks.getOrDefault(pos.toImmutable(), Blocks.AIR).getDefaultState();
            }
        };
    }

    private static EnumFacing pointed(World world, EnumFacing clicked) {
        return Blocks.TORCH.getStateForPlacement(world, AT, clicked, 0, 0, 0, 0, null).getValue(BlockTorch.FACING);
    }

    @Test
    void notInTheAir() {
        assertFalse(Blocks.TORCH.canPlaceBlockAt(world(Map.of()), AT));
        assertFalse(Blocks.TORCH.canPlaceBlockAt(world(Map.of(AT.up(), Blocks.STONE)), AT));
    }

    @Test
    void onTheGroundAndAtAWall() {
        World ground = world(Map.of(AT.down(), Blocks.STONE)), wall = world(Map.of(AT.west(), Blocks.STONE));
        assertTrue(Blocks.TORCH.canPlaceBlockAt(ground, AT));
        assertTrue(Blocks.TORCH.canPlaceBlockAt(wall, AT));
        assertEquals(EnumFacing.UP, pointed(ground, EnumFacing.UP));
        assertEquals(EnumFacing.EAST, pointed(wall, EnumFacing.EAST));
        assertEquals(EnumFacing.EAST, pointed(wall, EnumFacing.UP));
    }

    /** Glowstone is made of the glass material, so its top is no solid one, and it is on the list of what nothing hangs on (1.12.2's bytecode). */
    @Test
    void whatHoldsATorchOnTop() {
        for (Block b : List.of(Blocks.OAK_FENCE, Blocks.COBBLESTONE_WALL, Blocks.GLASS, Blocks.STONE)) {
            assertTrue(Blocks.TORCH.canPlaceBlockAt(world(Map.of(AT.down(), b)), AT), b.getRegistryName().toString());
        }
        for (Block b : List.of(Blocks.GLOWSTONE, Blocks.ICE, Blocks.LIT_PUMPKIN, Blocks.TORCH, Blocks.WATER)) {
            assertFalse(Blocks.TORCH.canPlaceBlockAt(world(Map.of(AT.down(), b)), AT), b.getRegistryName().toString());
        }
    }

    /** What 1.12.2 did not have answers as it does today. */
    @Test
    void aNewerFenceHoldsATorchToo() {
        for (var b : List.of(net.minecraft.world.level.block.Blocks.CHERRY_FENCE, net.minecraft.world.level.block.Blocks.BLACKSTONE_WALL)) {
            Block old = org.kylebeep.legacyconnector.v1_12_2.bridge.StatesBridge1122.toLegacy(b.defaultBlockState()).getBlock();
            assertTrue(Blocks.TORCH.canPlaceBlockAt(world(Map.of(AT.down(), old)), AT), b.toString());
            assertFalse(Blocks.TORCH.canPlaceBlockAt(world(Map.of(AT.west(), old)), AT), b.toString());
        }
    }

    @Test
    void whatHoldsNoTorchAtItsSide() {
        for (Block b : List.of(Blocks.GLOWSTONE, Blocks.GLASS, Blocks.ICE, Blocks.PISTON, Blocks.LEAVES, Blocks.OAK_FENCE)) {
            assertFalse(Blocks.TORCH.canPlaceBlockAt(world(Map.of(AT.west(), b)), AT), b.getRegistryName().toString());
        }
        for (Block b : List.of(Blocks.PUMPKIN, Blocks.MELON_BLOCK)) {
            assertTrue(Blocks.TORCH.canPlaceBlockAt(world(Map.of(AT.west(), b)), AT), b.getRegistryName().toString());
        }
    }

    /** A mod's block says itself how solid a face is, and may say itself whether it holds a torch. */
    private static class Machine extends Block {
        final BlockFaceShape top, side;
        final Boolean holds;
        EnumFacing asked;

        Machine(BlockFaceShape top, BlockFaceShape side, Boolean holds) {
            super(legacyconnector.v1_12_2.net.minecraft.block.material.Material.ROCK);
            this.top = top;
            this.side = side;
            this.holds = holds;
        }

        @Override
        public boolean isTopSolid(IBlockState state) {
            return false;
        }

        @Override
        public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing face) {
            asked = face;
            return face == EnumFacing.UP ? top : side;
        }

        @Override
        public boolean canPlaceTorchOnTop(IBlockState state, IBlockAccess world, BlockPos pos) {
            return holds != null ? holds : super.canPlaceTorchOnTop(state, world, pos);
        }
    }

    @Test
    void aModsBlockAnswersForItself() {
        for (BlockFaceShape shape : BlockFaceShape.values()) {
            Machine m = new Machine(shape, BlockFaceShape.UNDEFINED, null);
            boolean holds = shape == BlockFaceShape.SOLID || shape == BlockFaceShape.CENTER || shape == BlockFaceShape.CENTER_BIG;
            assertEquals(holds, Blocks.TORCH.canPlaceBlockAt(world(Map.of(AT.down(), m)), AT), "on top, " + shape);
            m = new Machine(BlockFaceShape.UNDEFINED, shape, null);
            assertEquals(shape == BlockFaceShape.SOLID, Blocks.TORCH.canPlaceBlockAt(world(Map.of(AT.west(), m)), AT), "at the side, " + shape);
            assertEquals(EnumFacing.EAST, m.asked);
        }
        assertFalse(Blocks.TORCH.canPlaceBlockAt(world(Map.of(AT.down(), new Machine(BlockFaceShape.SOLID, BlockFaceShape.SOLID, false))), AT));
        assertTrue(Blocks.TORCH.canPlaceBlockAt(world(Map.of(AT.down(), new Machine(BlockFaceShape.UNDEFINED, BlockFaceShape.UNDEFINED, true))), AT));
    }

    /** A mod's torch that hangs on more than the game's (it overrides the face the others ask of it, or where it may stand). */
    @Test
    void aModsTorchKeepsItsOwnRules() {
        BlockTorch lantern = new BlockTorch() {
            @Override
            public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing face) {
                return BlockFaceShape.CENTER;
            }

            @Override
            public boolean canPlaceBlockAt(World world, BlockPos pos) {
                return true;
            }
        };
        assertTrue(lantern.canPlaceBlockAt(world(Map.of()), AT));
        assertTrue(Blocks.TORCH.canPlaceBlockAt(world(Map.of(AT.down(), lantern)), AT));
        assertFalse(Blocks.TORCH.canPlaceBlockAt(world(Map.of(AT.down(), new BlockTorch() { })), AT));
    }

    /** Fences, walls and panes leave out more than torches do, and a pane joins glass. */
    @Test
    void theListsAreEachBlocksOwn() {
        assertFalse(Block.isExceptBlockForAttachWithPiston(Blocks.PUMPKIN));
        assertTrue(BlockFence.isExcepBlockForAttachWithPiston(Blocks.PUMPKIN));
        assertTrue(BlockWall.isExcepBlockForAttachWithPiston(Blocks.MELON_BLOCK));
        assertTrue(BlockPane.isExcepBlockForAttachWithPiston(Blocks.BARRIER));
        assertTrue(Block.isExceptBlockForAttachWithPiston(Blocks.TRAPDOOR));
        assertTrue(Block.isExceptBlockForAttachWithPiston(Blocks.GLASS));
        assertFalse(BlockPane.isExcepBlockForAttachWithPiston(Blocks.GLASS));
    }
}
