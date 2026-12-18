package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.material.LavaFluid;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSitesWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Coremod hook site (generic, {@code CoremodSitesWorld.LAVA_FIRE}): 1.7.10 coremods answered {@code BlockStaticLiquid.isFlammable}, whether lava
 * sets a block on fire (fireproofed blocks and areas). A no-op without such a hook.
 */
@CoremodHook
@Mixin(LavaFluid.class)
public abstract class LavaFluidFireHookMixin {
    @Inject(method = "isFlammable(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z", at = @At("HEAD"),
            cancellable = true, require = 0, remap = false)  // Forge 1.20.1 adds the Direction overload
    private void legacyconnector$coremodLavaFire(LevelReader level, BlockPos pos, Direction face, CallbackInfoReturnable<Boolean> cir) {
        if (!CoremodSitesWorld.LAVA_FIRE.listed()) return;
        Boolean answer = CoremodSitesWorld.lavaIgnites(level, pos);
        if (answer != null) cir.setReturnValue(answer);
    }
}
