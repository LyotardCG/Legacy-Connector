package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import org.kylebeep.legacyconnector.v1_19_2.migrate.Materials1192;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Mod blocks whose material no fluid flowed into up to 1.19.2 ({@link Materials1192#refusesFluid}); a block that holds fluids answers itself, as before. */
@Mixin(FlowingFluid.class)
public abstract class FlowingFluidMaterial1192Mixin {
    @ModifyReturnValue(method = "canHoldFluid", at = @At("RETURN"))
    private boolean legacyconnector$materialRefuses(boolean original, BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) {
        return original && (state.getBlock() instanceof LiquidBlockContainer || !Materials1192.refusesFluid(state));
    }
}
