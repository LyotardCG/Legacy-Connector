package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.LivingEntity;
import org.kylebeep.legacyconnector.v1_20_1.EnchantmentQueries1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** How much water slows an entity, as mods' hooks on 1.20.1's {@code EnchantmentHelper.getDepthStrider} answer it ({@link EnchantmentQueries1201}). */
@Mixin(value = LivingEntity.class, priority = 100)
public abstract class LivingEntityDepthStriderLegacy1201Mixin {
    @ModifyExpressionValue(method = "travel", require = 0, at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/world/entity/LivingEntity;getAttributeValue(Lnet/minecraft/core/Holder;)D"))
    private double legacyconnector$depthStrider(double efficiency) {
        return EnchantmentQueries1201.waterMovement((LivingEntity) (Object) this, efficiency);
    }
}
