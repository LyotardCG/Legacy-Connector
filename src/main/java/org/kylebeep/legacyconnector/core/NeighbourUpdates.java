package org.kylebeep.legacyconnector.core;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.v1_7_10.bridge.DeferredGenWrites;

/**
 * Neighbour updates of a legacy block write at the edge of the loaded area. The write tells the blocks around it, and telling one reads it: 1.7.10 and
 * 1.12.2 loaded (or generated) the chunk of that neighbour on the spot, which took one chunk's time. The modern game waits on the server thread until its
 * generation threads have finished that chunk, behind everything else they have to do: a structure's tile entity that grows a block two blocks from a
 * border stood the server still for more than a minute. The block itself is placed at once, where the mod wants it; a neighbour in a chunk that is not
 * loaded yet is told when it is ({@link DeferredGenWrites#updateWhenLoaded}, kept over a save), which nothing in a loaded chunk can tell from before.
 *
 * <p>Only while a legacy mod writes (or notifies) from the server thread: updates of the game and of modern mods are left as they are.
 */
public final class NeighbourUpdates {
    private NeighbourUpdates() {}

    /** Legacy writes with an unloaded chunk beside them that are running. Only the server thread changes it. */
    private static int atEdge;

    /** {@code level.setBlock}, with the updates of neighbours in chunks that are not loaded put off. */
    public static boolean setBlock(LevelAccessor level, BlockPos pos, BlockState state, int flags) {
        if (!enter(level, pos)) return level.setBlock(pos, state, flags);
        try {
            return level.setBlock(pos, state, flags);
        } finally {
            atEdge--;
        }
    }

    /** Runs a legacy mod's own notification of the blocks around {@code pos} the same way. */
    public static void notifying(LevelAccessor level, BlockPos pos, Runnable notify) {
        if (!enter(level, pos)) {
            notify.run();
            return;
        }
        try {
            notify.run();
        } finally {
            atEdge--;
        }
    }

    private static boolean enter(LevelAccessor access, BlockPos pos) {
        if (!(access instanceof ServerLevel level) || !level.getServer().isSameThread() || !besideMissing(pos, (cx, cz) -> ReadyChunks.ready(level, cx, cz))) return false;
        atEdge++;
        return true;
    }

    interface Loaded {
        boolean chunk(int cx, int cz);
    }

    /** Whether a chunk within two blocks (an update passes through a neighbour, as redstone and comparators do) is not loaded. */
    static boolean besideMissing(BlockPos pos, Loaded loaded) {
        int cx = pos.getX() >> 4, cz = pos.getZ() >> 4, x = pos.getX() & 15, z = pos.getZ() & 15;
        if (x > 1 && x < 14 && z > 1 && z < 14) return false;
        int x0 = x <= 1 ? -1 : 0, x1 = x >= 14 ? 1 : 0, z0 = z <= 1 ? -1 : 0, z1 = z >= 14 ? 1 : 0;
        for (int dx = x0; dx <= x1; dx++) {
            for (int dz = z0; dz <= z1; dz++) if ((dx | dz) != 0 && !loaded.chunk(cx + dx, cz + dz)) return true;
        }
        return false;
    }

    /** Asked before the game updates the block at {@code pos}: true when its chunk is not loaded and a legacy write is the cause. It is updated on arrival. */
    public static boolean putOff(LevelAccessor access, BlockPos pos, BlockState source) {
        if (atEdge == 0 || !(access instanceof ServerLevel level) || !level.getServer().isSameThread() || level.isOutsideBuildHeight(pos)
                || ReadyChunks.ready(level, pos.getX() >> 4, pos.getZ() >> 4)) return false;
        DeferredGenWrites.updateWhenLoaded(level, pos, source);
        return true;
    }

    private static final Direction[] SHAPE_ORDER = {Direction.WEST, Direction.EAST, Direction.NORTH, Direction.SOUTH, Direction.DOWN, Direction.UP};

    /**
     * {@code Block.updateFromNeighbourShapes} (its order), without the sides whose chunk is not loaded: the block connects to those when they arrive, as
     * the neighbour's update refreshes the shapes around it.
     */
    public static BlockState connected(BlockState state, LevelAccessor access, BlockPos pos) {
        if (!(access instanceof ServerLevel level) || !level.getServer().isSameThread()) return Block.updateFromNeighbourShapes(state, access, pos);
        for (Direction side : SHAPE_ORDER) {
            BlockPos at = pos.relative(side);
            if (ReadyChunks.ready(level, at.getX() >> 4, at.getZ() >> 4)) state = state.updateShape(side, level.getBlockState(at), level, pos, at);
        }
        return state;
    }
}
