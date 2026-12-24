package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.Shapes;
import org.junit.jupiter.api.Test;

class ShapeGuard1201Test {
    /** A level-like getter with no block entity anywhere (a real getter: not the empty one). */
    private static final BlockGetter NO_BLOCK_ENTITIES = new BlockGetter() {
        @Override public BlockEntity getBlockEntity(BlockPos pos) { return null; }
        @Override public BlockState getBlockState(BlockPos pos) { return null; }
        @Override public FluidState getFluidState(BlockPos pos) { return null; }
        @Override public int getHeight() { return 384; }
        @Override public int getMinBuildHeight() { return -64; }
    };

    private static final EntityBlock ENTITY_BLOCK = (pos, state) -> null;

    @Test
    void anEmptyGetterAnswersAnUnloadedBlocksShape() {
        NullPointerException thrown = new NullPointerException("mimic");
        assertSame(Shapes.block(), ShapeGuard1201.fallback(thrown, new Object(), null, EmptyBlockGetter.INSTANCE, BlockPos.ZERO, "getOcclusionShape"));
        assertSame(Shapes.empty(), ShapeGuard1201.fallback(thrown, new Object(), null, EmptyBlockGetter.INSTANCE, BlockPos.ZERO, "getInteractionShape"));
    }

    @Test
    void aBlockWithABlockEntityAskedWhereThereIsNoneAnswersTheDefault() {
        assertSame(Shapes.block(), ShapeGuard1201.fallback(new NullPointerException(), ENTITY_BLOCK, null, NO_BLOCK_ENTITIES, BlockPos.ZERO, "getShape"));
    }

    @Test
    void inARealLevelTheBlocksOwnExceptionGoesOn() {
        IllegalStateException thrown = new IllegalStateException("the block's own");
        IllegalStateException seen = assertThrows(IllegalStateException.class,
                () -> ShapeGuard1201.fallback(thrown, new Object(), null, NO_BLOCK_ENTITIES, BlockPos.ZERO, "getOcclusionShape"));
        assertSame(thrown, seen, "a block without a block entity, asked in a real getter: rethrown as it was");
    }
}
