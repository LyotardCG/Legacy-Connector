package org.kylebeep.legacyconnector.mixinplugin.late.replaced.mod;

import org.kylebeep.legacyconnector.mixinplugin.late.replaced.Targets;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The same priority as the layer's mixin and registered after it, so it applies second, unless the layer's still has a raised number. */
@Mixin(value = Targets.After.class, priority = 1000)
public abstract class AfterMixin {
    @Shadow public String log;

    @Inject(method = "absorb", at = @At("HEAD"))
    private void mod$head(int a, CallbackInfoReturnable<Integer> cir) {
        log += "mod ";
    }
}
