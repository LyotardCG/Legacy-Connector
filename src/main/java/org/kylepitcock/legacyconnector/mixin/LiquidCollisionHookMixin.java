package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSites;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Coremod hook site (generic, {@code CoremodSites.LIQUID_BOXES}): 1.7.10 coremods added collision boxes to liquids for some entities (standing on water).
 * A no-op without such a hook.
 */
@CoremodHook
@Mixin(LiquidBlock.class)
public abstract class LiquidCollisionHookMixin {
    @Inject(method = "getCollisionShape", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$coremodLiquidShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context, CallbackInfoReturnable<VoxelShape> cir) {
        if (!CoremodSites.LIQUID_BOXES.listed()) return;
        VoxelShape shape = CoremodSites.liquidShape(state, level, pos, context);
        if (shape != null) cir.setReturnValue(shape);
    }
}
