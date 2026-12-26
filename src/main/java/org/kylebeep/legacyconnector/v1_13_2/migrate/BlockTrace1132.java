package org.kylebeep.legacyconnector.v1_13_2.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A block class that overrides Forge 25's {@code getRayTraceResult(state, world, pos, start, end, original)}; {@code original} is null for a miss. */
public interface BlockTrace1132 {
    HitResult getRayTraceResult(BlockState state, Level level, BlockPos pos, Vec3 start, Vec3 end, HitResult original);
}
