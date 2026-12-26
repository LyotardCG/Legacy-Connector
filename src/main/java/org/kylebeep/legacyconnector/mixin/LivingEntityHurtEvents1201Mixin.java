package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.Stack;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import org.kylebeep.legacyconnector.v1_20_1.migrate.DamageHooks1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Slice;

/** Forge 1.20.1's hurt and damage events at the places Forge's patch of {@code LivingEntity.actuallyHurt} posted them ({@link DamageHooks1201}). */
@Mixin(LivingEntity.class)
public abstract class LivingEntityHurtEvents1201Mixin {
    @Shadow protected Stack<DamageContainer> damageContainers;

    @ModifyExpressionValue(method = "actuallyHurt", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/world/entity/LivingEntity;isInvulnerableTo(Lnet/minecraft/world/damagesource/DamageSource;)Z"))
    private boolean legacyconnector$hurtEvent(boolean invulnerable, @Local(argsOnly = true) DamageSource source) {
        return invulnerable || !DamageHooks1201.hurt((LivingEntity) (Object) this, source, damageContainers.peek());
    }

    @ModifyExpressionValue(method = "actuallyHurt", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/neoforged/neoforge/common/damagesource/DamageContainer;getNewDamage()F"),
            slice = @Slice(from = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;setAbsorptionAmount(F)V")))
    private float legacyconnector$damageEvent(float damage, @Local(argsOnly = true) DamageSource source) {
        return DamageHooks1201.damage((LivingEntity) (Object) this, source, damageContainers.peek());
    }
}
