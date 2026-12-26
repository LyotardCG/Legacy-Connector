package org.kylebeep.legacyconnector.mixinplugin.late.replaced.layer;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import org.kylebeep.legacyconnector.mixinplugin.late.replaced.Targets;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Stands for a mixin of the layer, at Mixin's own priority: every hook is required. */
@Mixin({Targets.Same.class, Targets.Higher.class, Targets.Broken.class, Targets.After.class})
public abstract class HookMixin {
    private static final String ARMOR = "Lorg/kylebeep/legacyconnector/mixinplugin/late/replaced/Targets;armor(I)I";
    @Shadow(remap = false) public String log; // Mixin wants it so in a mixin of several classes

    @Inject(method = "absorb", at = @At("HEAD"))
    private void layer$head(int a, CallbackInfoReturnable<Integer> cir) {
        log += "layer ";
    }

    @Inject(method = "absorb", at = @At(value = "INVOKE", target = ARMOR))
    private void layer$inject(int a, CallbackInfoReturnable<Integer> cir) {
        log += "inject ";
    }

    @WrapOperation(method = "absorb", at = @At(value = "INVOKE", target = ARMOR))
    private int layer$wrap(int a, Operation<Integer> original, @Local(argsOnly = true) int argument) {
        log += "wrap" + argument + " ";
        return original.call(a);
    }

    @ModifyExpressionValue(method = "absorb", at = @At(value = "INVOKE", target = ARMOR))
    private int layer$value(int value) {
        log += "value ";
        return value;
    }

    @ModifyReturnValue(method = "absorb", at = @At("RETURN"))
    private int layer$return(int value) {
        log += "return ";
        return value;
    }
}
