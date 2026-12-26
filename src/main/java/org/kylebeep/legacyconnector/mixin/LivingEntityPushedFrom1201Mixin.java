package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.kylebeep.legacyconnector.v1_20_1.migrate.DamageRules1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A hit of a legacy mod's damage pushes the victim away from the attacker, as up to 1.20.1 ({@link DamageRules1201#pushedFrom}). */
@Mixin(LivingEntity.class)
public abstract class LivingEntityPushedFrom1201Mixin {
    @WrapOperation(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;knockback(DDD)V"))
    private void legacyconnector$push(LivingEntity self, double strength, double x, double z, Operation<Void> original, @Local(argsOnly = true) DamageSource source,
            @Share("from") LocalRef<double[]> from) {
        double[] f = DamageRules1201.pushedFrom(self, source);
        from.set(f);
        if (f == null) original.call(self, strength, x, z);
        else original.call(self, strength, f[0], f[1]);
    }

    @WrapOperation(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;indicateDamage(DD)V"))
    private void legacyconnector$indicate(LivingEntity self, double x, double z, Operation<Void> original, @Share("from") LocalRef<double[]> from) {
        double[] f = from.get();
        if (f == null) original.call(self, x, z);
        else original.call(self, f[0], f[1]);
    }
}
