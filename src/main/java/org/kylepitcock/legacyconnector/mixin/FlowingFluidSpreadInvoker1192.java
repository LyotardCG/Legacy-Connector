package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** 1.21.1's private {@code FlowingFluid.spreadToSides}, for the 1.19.2 call (LinkGaps1192.spreadToSides). */
@Mixin(FlowingFluid.class)
public interface FlowingFluidSpreadInvoker1192 {
    @Invoker("spreadToSides")
    void legacyconnector$spreadToSides(Level level, BlockPos pos, FluidState fluid, BlockState state);
}
