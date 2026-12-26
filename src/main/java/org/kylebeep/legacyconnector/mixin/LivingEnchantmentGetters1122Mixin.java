package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.kylebeep.legacyconnector.core.LegacyMods;
import org.kylebeep.legacyconnector.v1_12_2.bridge.EnchantmentGetters1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The knockback and burning time 1.12.2 mods' hooks on the enchantment getters give ({@code EnchantmentGetters1122}); nothing without such a hook. */
@Mixin(LivingEntity.class)
public abstract class LivingEnchantmentGetters1122Mixin {
    @ModifyReturnValue(method = "getKnockback", at = @At("RETURN"), require = 0)
    private float legacyconnector$hookedKnockback(float knockback, Entity target, DamageSource source) {
        return LegacyMods.hasFamily("1.12.2") ? EnchantmentGetters1122.knockback((LivingEntity) (Object) this, knockback) : knockback;
    }

    @ModifyExpressionValue(method = "igniteForTicks", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;ceil(D)I"), require = 0)
    private int legacyconnector$hookedBurning(int modern, @Local(argsOnly = true) int ticks) {
        return LegacyMods.hasFamily("1.12.2") ? EnchantmentGetters1122.burning((LivingEntity) (Object) this, ticks, modern) : modern;
    }
}
