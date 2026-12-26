package org.kylebeep.legacyconnector.core;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.SupportType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A hosted legacy block whose class answers Forge's {@code isSideSolid} or {@code canPlaceTorchOnTop} itself: a pipe with a facade, a frame, a thin
 * machine that carries a torch, a lever or a rail although its shape is no full face. The modern game reads the state's shape instead, cached without a world.
 */
public interface SolidFaces {
    /** The mod's own {@code isSideSolid} for the face, or null when its class has none (the shape decides). */
    Boolean mcc$sideSolid(BlockState state, BlockGetter getter, BlockPos pos, Direction face);

    /** Whether the mod's own {@code canPlaceTorchOnTop} says yes; false when its class has none. */
    boolean mcc$torchOnTop(BlockState state, BlockGetter getter, BlockPos pos);

    /** Forge's {@code World.isSideSolid} of a loaded position: the block's own answer first, else the modern sturdy face. */
    static boolean isSideSolid(BlockState state, BlockGetter getter, BlockPos pos, Direction face) {
        Boolean own = state.getBlock() instanceof SolidFaces f ? f.mcc$sideSolid(state, getter, pos, face) : null;
        return own != null ? own : state.isFaceSturdy(getter, pos, face);
    }

    /**
     * Whether something may hold on to a face whose shape does not support it: only ever a yes, a face the shape supports stays one. The top also takes
     * what needs its middle alone when the mod lets a torch stand there.
     */
    default boolean mcc$supports(BlockState state, BlockGetter getter, BlockPos pos, Direction face, SupportType type) {
        return Boolean.TRUE.equals(mcc$sideSolid(state, getter, pos, face))
                || type == SupportType.CENTER && face == Direction.UP && mcc$torchOnTop(state, getter, pos);
    }
}
