package org.kylebeep.legacyconnector.v1_17_1.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.world.ticks.TickPriority;

/**
 * Minecraft 1.17's {@code net.minecraft.world.level.TickList} ({@code level.getBlockTicks()}, {@code getLiquidTicks()}): the scheduled block or fluid
 * ticks. 1.18 replaced it by {@code LevelTicks} and the {@code scheduleTick} calls of the level; forward stage A2 renames the interface here and
 * {@link Ticks1171} answers the getters with a view of the host's ticks.
 */
public interface TickList1171<T> {
    boolean hasScheduledTick(BlockPos pos, T type);

    default void scheduleTick(BlockPos pos, T type, int delay) {
        scheduleTick(pos, type, delay, TickPriority.NORMAL);
    }

    void scheduleTick(BlockPos pos, T type, int delay, TickPriority priority);

    boolean willTickThisTick(BlockPos pos, T type);

    /** Not asked before 1.17. */
    default int size() {
        return 0;
    }
}
