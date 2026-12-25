package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.LivingEntity;
import org.kylepitcock.legacyconnector.core.GravityHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The gravity a living entity moves with (Forge's gravity attribute, read first; the later read is the swim speed), through {@link GravityHooks}. */
@Mixin(LivingEntity.class)
public abstract class LivingGravityHookMixin {
    @ModifyExpressionValue(method = "travel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ai/attributes/AttributeInstance;getValue()D", ordinal = 0), require = 0)
    private double legacyconnector$coremodGravity(double gravity) {
        return GravityHooks.apply((LivingEntity) (Object) this, gravity);
    }
}
