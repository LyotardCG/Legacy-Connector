package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import org.kylepitcock.legacyconnector.core.GravityHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The gravity of a thrown projectile, through {@link GravityHooks}. */
@Mixin(ThrowableProjectile.class)
public abstract class ThrowableGravityHookMixin {
    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/projectile/ThrowableProjectile;getGravity()F"), require = 0)
    private float legacyconnector$coremodGravity(float gravity) {
        return (float) GravityHooks.apply((ThrowableProjectile) (Object) this, gravity);
    }
}
