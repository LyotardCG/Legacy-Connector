package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.world.effect.AttackDamageMobEffect;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSitesMobs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Strength and Weakness ask the 1.7.10 coremod hooks for their damage (Forge 1.20.1 only: 1.21 replaces the effect's modifier instead). */
@Mixin(AttackDamageMobEffect.class)
public abstract class EffectDamageCurveMixin {
    @Inject(method = "getAttributeModifierValue", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$curve(int amplifier, AttributeModifier modifier, CallbackInfoReturnable<Double> cir) {
        Double damage = CoremodSitesMobs.damageCurve((MobEffect) (Object) this, amplifier);
        if (damage != null) cir.setReturnValue(damage);
    }
}
