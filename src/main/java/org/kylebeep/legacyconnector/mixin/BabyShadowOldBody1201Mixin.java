package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.world.entity.Mob;
import org.kylebeep.legacyconnector.v1_20_1.migrate.OldBody1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Up to 1.20.1 {@code getScale()} was the factor of the box only, and {@code EntityRenderDispatcher.renderShadow} halved a baby's shadow itself. A legacy mob's
 * override of it answers {@code getAgeScale()} now, which this renderer multiplies the shadow by, so such a mob gets the old half.
 */
@Mixin(MobRenderer.class)
public abstract class BabyShadowOldBody1201Mixin {
    @WrapOperation(method = "getShadowRadius(Lnet/minecraft/world/entity/Mob;)F",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Mob;getAgeScale()F"))
    private float legacyconnector$half(Mob mob, Operation<Float> original) {
        return OldBody1201.old(mob) ? (mob.isBaby() ? 0.5F : 1.0F) : original.call(mob);
    }
}
