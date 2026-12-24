package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The level and position a 1.16 to 1.20 {@code isPathfindable(state, level, pos, type)} override was given. 1.20.5 dropped both, so the bridged
 * override (forward/1.20.1/mc-bridges.tsv) reads them here: the pathfinder's own check of a block's path type
 * ({@code WalkNodeEvaluator.getPathTypeFromState(level, pos)}, which walking, flying and amphibious mobs and the random stroll goals use) sets them
 * around its call ({@code PathfindingContextMixin}). Elsewhere (a few goals and spawn checks ask the state alone) the override gets an empty level and
 * the origin, never null: a block that looked at its neighbours (Blue Skies' dripstone: {@code pos.relative(dir)}) crashed the server tick with null.
 */
public final class PathContext1201 {
    private PathContext1201() {}

    /** The level and position of the check in progress on this thread. */
    public static final class Frame {
        BlockGetter level;
        BlockPos pos;
    }

    private static final ThreadLocal<Frame> FRAME = ThreadLocal.withInitial(Frame::new);

    /** The frame to fill; the caller restores {@code level}/{@code pos} it found when its check ends (checks nest). */
    public static Frame frame() {
        return FRAME.get();
    }

    public static BlockGetter swapLevel(Frame frame, BlockGetter level) {
        BlockGetter old = frame.level;
        frame.level = level;
        return old;
    }

    public static BlockPos swapPos(Frame frame, BlockPos pos) {
        BlockPos old = frame.pos;
        frame.pos = pos;
        return old;
    }

    /** The level argument of a bridged {@code isPathfindable} override. */
    public static BlockGetter level(BlockState state) {
        BlockGetter level = FRAME.get().level;
        return level != null ? level : EmptyBlockGetter.INSTANCE;
    }

    /** The position argument of a bridged {@code isPathfindable} override (an immutable copy: the pathfinder moves a mutable position). */
    public static BlockPos pos(BlockState state) {
        BlockPos pos = FRAME.get().pos;
        return pos != null ? pos.immutable() : BlockPos.ZERO;
    }
}
