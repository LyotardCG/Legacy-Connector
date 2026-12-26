package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.effect.MobEffectInstance;
import org.kylebeep.legacyconnector.v1_20_1.migrate.EffectStrength1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A legacy mod's effect keeps the strength the mod gave it ({@link EffectStrength1201}). */
@Mixin(MobEffectInstance.class)
public abstract class EffectStrength1201Mixin implements EffectStrength1201.Given {
    @Shadow
    private int amplifier;
    /** The strength a legacy mod gave, 0 when both versions read it alike; it counts while it is the effect's. */
    @Unique
    private int legacyconnector$given;

    @WrapOperation(method = "<init>(Lnet/minecraft/core/Holder;IIZZZLnet/minecraft/world/effect/MobEffectInstance;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;clamp(III)I"))
    private int legacyconnector$keep(int strength, int min, int max, Operation<Integer> original) {
        if (!EffectStrength1201.old(strength)) return original.call(strength, min, max);
        legacyconnector$given = strength;
        return strength;
    }

    @Inject(method = "setDetailsFrom", at = @At("RETURN"))
    private void legacyconnector$copied(MobEffectInstance from, CallbackInfo ci) {
        legacyconnector$take(from);
    }

    @Inject(method = "update", at = @At("RETURN"))
    private void legacyconnector$updated(MobEffectInstance from, CallbackInfoReturnable<Boolean> cir) {
        legacyconnector$take(from);
    }

    @ModifyExpressionValue(method = "asDetails", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/effect/MobEffectInstance;getAmplifier()I"))
    private int legacyconnector$saved(int strength) {
        return EffectStrength1201.saved(strength, legacyconnector$oldStrength());
    }

    @Unique
    private void legacyconnector$take(MobEffectInstance from) {
        int old = ((EffectStrength1201.Given) from).legacyconnector$oldStrength();
        if (old != 0 && old == amplifier) legacyconnector$given = old;
    }

    @Override
    public int legacyconnector$oldStrength() {
        return legacyconnector$given == amplifier ? legacyconnector$given : 0;
    }

    @Override
    public void legacyconnector$sentStrength(int strength) {
        amplifier = strength;
        legacyconnector$given = strength;
    }
}
