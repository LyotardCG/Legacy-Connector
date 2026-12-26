package org.kylebeep.legacyconnector.v1_17_1.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.ticks.ScheduledTick;
import net.minecraft.world.ticks.TickContainerAccess;
import net.minecraft.world.ticks.TickPriority;

/**
 * Forward stage A2 (1.17.1 to 1.18.2), tick lists: {@code getBlockTicks()} and {@code getLiquidTicks()} of a level, a generation region or a chunk
 * answer a {@link TickList1171} over the host's ticks ({@code forward/1.17.1/mc-calls.tsv}). A level schedules through its own {@code scheduleTick}
 * (the delay counted from the level's time, as 1.17 did); a chunk that is still generating has no time yet, so its tick is saved due at load, which is
 * when 1.17's proto chunk ticks ran too.
 */
public final class Ticks1171 {
    private Ticks1171() {
    }

    public static TickList1171<Block> blockTicks(Object owner) {
        return of(owner, false);
    }

    public static TickList1171<Fluid> liquidTicks(Object owner) {
        return of(owner, true);
    }

    /** {@code serverLevel.getBlockTicks()} of 1.16 and 1.17 (typed {@code ServerTickList}). */
    public static ServerTickList1171<Block> serverBlockTicks(Object level) {
        return new ServerTickList1171<>((net.minecraft.server.level.ServerLevel) level, false);
    }

    /** {@code serverLevel.getLiquidTicks()} of 1.16 and 1.17. */
    public static ServerTickList1171<Fluid> serverLiquidTicks(Object level) {
        return new ServerTickList1171<>((net.minecraft.server.level.ServerLevel) level, true);
    }

    @SuppressWarnings("unchecked")
    private static <T> TickList1171<T> of(Object owner, boolean fluids) {
        if (owner instanceof LevelChunk chunk) owner = chunk.getLevel();
        // 1.16/1.17's server level answered its ServerTickList whatever the static type of the call (mods test instanceof ServerTickList)
        if (owner instanceof net.minecraft.server.level.ServerLevel server) return new ServerTickList1171<>(server, fluids);
        if (owner instanceof LevelAccessor level) return (TickList1171<T>) new LevelView<>(level, fluids);
        if (owner instanceof ChunkAccess chunk) return (TickList1171<T>) new ChunkView<>(chunk, fluids);
        throw new IllegalArgumentException("not a level or chunk: " + owner);
    }

    private record LevelView<T>(LevelAccessor level, boolean fluids) implements TickList1171<T> {
        @Override
        public boolean hasScheduledTick(BlockPos pos, T type) {
            return fluids ? level.getFluidTicks().hasScheduledTick(pos, (Fluid) type) : level.getBlockTicks().hasScheduledTick(pos, (Block) type);
        }

        @Override
        public void scheduleTick(BlockPos pos, T type, int delay, TickPriority priority) {
            if (fluids) level.scheduleTick(pos, (Fluid) type, delay, priority);
            else level.scheduleTick(pos, (Block) type, delay, priority);
        }

        @Override
        public boolean willTickThisTick(BlockPos pos, T type) {
            return fluids ? level.getFluidTicks().willTickThisTick(pos, (Fluid) type) : level.getBlockTicks().willTickThisTick(pos, (Block) type);
        }

        @Override
        public int size() {
            return fluids ? level.getFluidTicks().count() : level.getBlockTicks().count();
        }
    }

    private record ChunkView<T>(ChunkAccess chunk, boolean fluids) implements TickList1171<T> {
        @SuppressWarnings("unchecked")
        private TickContainerAccess<T> ticks() {
            return (TickContainerAccess<T>) (fluids ? chunk.getFluidTicks() : chunk.getBlockTicks());
        }

        @Override
        public boolean hasScheduledTick(BlockPos pos, T type) {
            return ticks().hasScheduledTick(pos, type);
        }

        @Override
        public void scheduleTick(BlockPos pos, T type, int delay, TickPriority priority) {
            ticks().schedule(new ScheduledTick<>(type, pos, delay, priority, 0L));
        }

        @Override
        public boolean willTickThisTick(BlockPos pos, T type) {
            return false; // a generating chunk does not tick
        }

        @Override
        public int size() {
            return ticks().count();
        }
    }

    /** The tick list a mod's own level answers, as the ticks 1.18 asks a level for. */
    public static <T> net.minecraft.world.ticks.LevelTickAccess<T> access(TickList1171<T> list) {
        return list == null ? null : new OwnTicks<>(list);
    }

    private record OwnTicks<T>(TickList1171<T> list) implements net.minecraft.world.ticks.LevelTickAccess<T> {
        @Override
        public void schedule(ScheduledTick<T> tick) {
            long now = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer() instanceof net.minecraft.server.MinecraftServer server
                    && server.overworld() != null ? server.overworld().getGameTime() : tick.triggerTick();
            list.scheduleTick(tick.pos(), tick.type(), (int) Math.max(0L, tick.triggerTick() - now), tick.priority());
        }

        @Override
        public boolean hasScheduledTick(BlockPos pos, T type) {
            return list.hasScheduledTick(pos, type);
        }

        @Override
        public boolean willTickThisTick(BlockPos pos, T type) {
            return list.willTickThisTick(pos, type);
        }

        @Override
        public int count() {
            return list.size();
        }
    }

    /** {@code protoChunk.getBlockTicks()} with 1.17's own return type. */
    public static ProtoTickList1171<Block> protoBlockTicks(net.minecraft.world.level.chunk.ProtoChunk chunk) {
        return new ProtoView<>(of(chunk, false));
    }

    /** {@code protoChunk.getLiquidTicks()} with 1.17's own return type. */
    public static ProtoTickList1171<Fluid> protoLiquidTicks(net.minecraft.world.level.chunk.ProtoChunk chunk) {
        return new ProtoView<>(of(chunk, true));
    }

    private record ProtoView<T>(TickList1171<T> ticks) implements ProtoTickList1171<T> {
        @Override
        public boolean hasScheduledTick(BlockPos pos, T type) {
            return ticks.hasScheduledTick(pos, type);
        }

        @Override
        public void scheduleTick(BlockPos pos, T type, int delay, TickPriority priority) {
            ticks.scheduleTick(pos, type, delay, priority);
        }

        @Override
        public boolean willTickThisTick(BlockPos pos, T type) {
            return ticks.willTickThisTick(pos, type);
        }

        @Override
        public int size() {
            return ticks.size();
        }
    }
}
