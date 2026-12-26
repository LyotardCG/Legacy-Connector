package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.LivingEntity;
import org.kylebeep.legacyconnector.v1_18_2.migrate.RiderControl1182;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A 1.13 to 1.18.2 mod's mob whose rider may not steer it walks as without a rider ({@link RiderControl1182}). */
@Mixin(LivingEntity.class)
public abstract class LivingRiderControl1182Mixin {
    @ModifyExpressionValue(method = "aiStep", at = @At(value = "INVOKE", target = "getControllingPassenger()Lnet/minecraft/world/entity/LivingEntity;"), require = 0)
    private LivingEntity legacyconnector$rider(LivingEntity rider) {
        return rider != null && RiderControl1182.refusesRider((LivingEntity) (Object) this) ? null : rider;
    }
}
