package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The place of a 1.16 block entity made by {@code type.create()} inside a block's {@code createTileEntity} (CC: Tweaked's computers): the stage's
 * {@code newBlockEntity(pos, state)} records the place, and the block entity must be made there, or 1.21.1's {@code LevelChunk.setBlockEntity} (which
 * binds at {@code getBlockPos()}) leaves it without a level when a block's {@code onPlace} asks {@code getBlockEntity} for it.
 */
class BlockEntityPlace1165Test {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    /** What the synthesized {@code newBlockEntity(pos, state)} does around a {@code createTileEntity} that answers {@code type.create()}. */
    private static BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        BlockEntity1165.next(pos, state);
        return BlockEntity1165.done(BlockEntity1165.create(BlockEntityType.CHEST));
    }

    @Test
    void typeCreateInsideNewBlockEntityTakesTheRecordedPlace() {
        BlockPos pos = new BlockPos(-2, 149, 0);
        BlockState state = Blocks.CHEST.defaultBlockState().setValue(net.minecraft.world.level.block.ChestBlock.FACING, net.minecraft.core.Direction.EAST);
        BlockEntity be = newBlockEntity(pos, state);
        assertEquals(pos, be.getBlockPos());
        assertSame(state, be.getBlockState());
    }

    @Test
    void typeCreateWithoutARecordedPlaceIsAtTheOrigin() {
        newBlockEntity(new BlockPos(5, 70, 5), Blocks.CHEST.defaultBlockState());
        BlockEntity be = BlockEntity1165.create(BlockEntityType.CHEST);
        assertEquals(BlockPos.ZERO, be.getBlockPos());
        assertSame(Blocks.CHEST, be.getBlockState().getBlock());
    }

    @Test
    void aStateTheTypeRefusesFallsBackToOneOfItsBlocksButKeepsThePlace() {
        BlockPos pos = new BlockPos(1, 2, 3);
        BlockEntity be = newBlockEntity(pos, Blocks.STONE.defaultBlockState());
        assertEquals(pos, be.getBlockPos());
        assertSame(Blocks.CHEST, be.getBlockState().getBlock());
    }
}
