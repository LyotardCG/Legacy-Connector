package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.kylebeep.legacyconnector.core.EffectTickGuard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** An old mod's effect whose tick needs a client class on a dedicated server, or a member 1.21.1 lacks, does not end the server ({@link EffectTickGuard}). */
@Mixin(MobEffectInstance.class)
public abstract class EffectTickGuardMixin {
    @WrapOperation(method = "applyEffect", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/effect/MobEffect;applyEffectTick(Lnet/minecraft/world/entity/LivingEntity;I)V"), require = 0)
    private void legacyconnector$containTick(MobEffect effect, LivingEntity entity, int amplifier, Operation<Void> original) {
        try {
            original.call(effect, entity, amplifier);
        } catch (RuntimeException e) {
            if (!EffectTickGuard.contain(effect, e)) throw e;
        }
    }
}
