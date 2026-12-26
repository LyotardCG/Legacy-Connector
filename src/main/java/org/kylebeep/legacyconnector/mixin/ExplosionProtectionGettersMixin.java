package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.level.Explosion;
import org.kylebeep.legacyconnector.core.LegacyMods;
import org.kylebeep.legacyconnector.v1_12_2.bridge.EnchantmentGetters1122;
import org.kylebeep.legacyconnector.v1_20_1.EnchantmentQueries1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The blast knockback mods' hooks leave: 1.12.2's on {@code EnchantmentProtection.getBlastDamageReduction} ({@code EnchantmentGetters1122}), 1.14.4 to
 * 1.20.1's on {@code ProtectionEnchantment.getExplosionKnockbackAfterDampener} ({@code EnchantmentQueries1201}).
 * Local 24 is the factor before the entity's resistance, as in {@code ExplosionKnockbackHookMixin}.
 */
@Mixin(Explosion.class)
public abstract class ExplosionProtectionGettersMixin {
    @WrapOperation(method = "explode", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;getAttributeValue(Lnet/minecraft/core/Holder;)D"), require = 0)
    private double legacyconnector$hookedKnockback(LivingEntity entity, Holder<Attribute> attribute, Operation<Double> original, @Local(index = 24) double factor) {
        double resistance = EnchantmentQueries1201.attribute(entity, attribute, original.call(entity, attribute));
        if (LegacyMods.hasFamily("1.12.2")) resistance = EnchantmentGetters1122.blastResistance(entity, factor, resistance);
        return EnchantmentQueries1201.blastResistance(entity, factor, resistance);
    }
}
