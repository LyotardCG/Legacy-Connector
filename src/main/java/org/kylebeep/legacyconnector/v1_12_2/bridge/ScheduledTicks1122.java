package org.kylebeep.legacyconnector.v1_12_2.bridge;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.core.LateUpdates;

/**
 * 1.12's {@code Block.randomTick} called {@code updateTick}: a vanilla crop, sapling, stem or vine grew in updateTick, and a scheduled update
 * ({@code World.scheduleUpdate}, as growth accelerators use) ran exactly that. 1.21 moved the work into {@code randomTick} and left the scheduled
 * tick of those blocks empty, so a legacy scheduled update of a modern block that ticks randomly but has no scheduled tick of its own runs its
 * random tick when it is due. Blocks with a scheduled tick of their own (legacy blocks' hosts, fire, liquids, redstone) are scheduled as before.
 */
public final class ScheduledTicks1122 {
    private ScheduledTicks1122() {}

    /** Whether the block's class (below BlockBehaviour) declares the scheduled {@code tick}. */
    private static final ClassValue<Boolean> OWN_TICK = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            for (Class<?> c = type; c != null && c != Block.class && c != BlockBehaviour.class && c != Object.class; c = c.getSuperclass()) {
                if (org.kylebeep.legacyconnector.util.OwnMethods.declares(c, "tick", BlockState.class, ServerLevel.class, BlockPos.class, RandomSource.class)) return true;
            }
            return false;
        }
    };

    /** Whether 1.12's scheduled update of this block is the modern block's random tick. */
    public static boolean runsAsRandomTick(BlockState state) {
        return state != null && !(state.getBlock() instanceof org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122Block)
                && state.isRandomlyTicking() && !OWN_TICK.get(state.getBlock().getClass());
    }

    /**
     * Schedules a legacy update of the block at {@code pos} that 1.21 runs as a random tick; false when the block keeps its own scheduled tick
     * (or is not there), so the caller schedules the modern tick as before.
     */
    public static boolean schedule(ServerLevel level, BlockPos pos, Block block, int delay) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(block) || !runsAsRandomTick(state)) return false;
        BlockPos at = pos.immutable();
        LateUpdates.add(level, at, block, delay, () -> level.getBlockState(at).randomTick(level, at, level.getRandom()));
        return true;
    }

    /** Whether such an update is waiting at {@code pos} (1.12's isUpdateScheduled). */
    public static boolean pending(ServerLevel level, BlockPos pos, Block block) {
        return LateUpdates.waits(level, pos, block);
    }
}
