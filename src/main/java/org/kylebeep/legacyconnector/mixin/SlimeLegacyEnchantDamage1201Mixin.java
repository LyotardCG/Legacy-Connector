package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Slime;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyEnchantDamageEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The post-attack effects of a slime's contact hit ({@code Slime.dealDamage}): a translated 1.20.1 entity's own {@code doEnchantDamageEffects} ({@link LegacyEnchantDamageEffects}). */
@Mixin(Slime.class)
public abstract class SlimeLegacyEnchantDamage1201Mixin {
    @WrapOperation(method = "dealDamage", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;doPostAttackEffects("
            + "Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;)V"))
    private void legacyconnector$legacyEnchantDamage(ServerLevel level, Entity target, DamageSource source, Operation<Void> original) {
        if (this instanceof LegacyEnchantDamageEffects) LegacyEnchantDamageEffects.postAttack(this, level, target, source);
        else original.call(level, target, source);
    }
}
