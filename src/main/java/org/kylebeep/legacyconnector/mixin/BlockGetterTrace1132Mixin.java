package org.kylebeep.legacyconnector.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.kylebeep.legacyconnector.v1_13_2.migrate.BlockTrace1132;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Forge 25 (1.13.2) let a block change the hit a ray trace found in it. A block the trace ignores (an empty shape) was not asked. Applied only with a 1.13.2
 * mod ({@code LegacyMixinPlugin}). Priority as in {@link BlockGetterClipHookMixin}.
 */
@Mixin(value = BlockGetter.class, priority = 1100)
public interface BlockGetterTrace1132Mixin {
    @Inject(method = "clipWithInteractionOverride", at = @At("RETURN"), cancellable = true, require = 0)
    private void legacyconnector$blockTrace(Vec3 start, Vec3 end, BlockPos pos, VoxelShape shape, BlockState state, CallbackInfoReturnable<BlockHitResult> cir) {
        if (!(state.getBlock() instanceof BlockTrace1132 block) || shape.isEmpty() || !((Object) this instanceof Level level)) return;
        HitResult own = block.getRayTraceResult(state, level, pos, start, end, cir.getReturnValue());
        if (own == null) cir.setReturnValue(null);
        else if (own instanceof BlockHitResult hit && hit != cir.getReturnValue()) cir.setReturnValue(hit);
    }
}
