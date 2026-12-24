package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSitesCollision;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Coremod hook site (generic, {@code CoremodSitesCollision.RAY_START/RAY_RESULT}): 1.7.10 coremods patched {@code World.rayTraceBlocks} to be told where
 * a trace runs and to answer its hit (a block whose box reaches into other blocks' space is hit there). The modern trace of a level is
 * {@code BlockGetter.clip}; the hooks are asked at its end. A no-op without such hooks.
 * <p>Priority 1100: Lithium overwrites {@code clip} (priority 1000), and Mixin refuses an injector of the same priority into a method another
 * mixin merged, whatever its {@code require}; the whole mixin then fails to apply.
 */
@CoremodHook
@Mixin(value = BlockGetter.class, priority = 1100)
public interface BlockGetterClipHookMixin {
    @Inject(method = "clip", at = @At("RETURN"), cancellable = true, require = 0)
    private void legacyconnector$coremodRayTrace(ClipContext context, CallbackInfoReturnable<BlockHitResult> cir) {
        if (!CoremodSitesCollision.RAY_RESULT.listed() || !((Object) this instanceof Level level)) return;
        BlockHitResult hit = CoremodSitesCollision.clip(level, context, cir.getReturnValue());
        if (hit != cir.getReturnValue()) cir.setReturnValue(hit);
    }
}
