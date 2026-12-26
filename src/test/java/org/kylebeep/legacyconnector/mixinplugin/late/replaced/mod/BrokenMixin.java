package org.kylebeep.legacyconnector.mixinplugin.late.replaced.mod;

import org.kylebeep.legacyconnector.mixinplugin.late.replaced.Targets;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Fails: its place does not exist and it is required. */
@Mixin(value = Targets.Broken.class, priority = 3000)
public abstract class BrokenMixin {
    @Inject(method = "absorb", at = @At(value = "INVOKE", target = "Ljava/lang/String;length()I"), require = 1)
    private void mod$nowhere(int a, CallbackInfoReturnable<Integer> cir) {}
}
