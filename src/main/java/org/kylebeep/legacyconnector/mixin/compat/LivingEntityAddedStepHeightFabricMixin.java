package org.kylebeep.legacyconnector.mixin.compat;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.LivingEntity;
import org.kylebeep.legacyconnector.compat.fabric.AddedAttributes;
import org.kylebeep.legacyconnector.mixinplugin.OnlyWithMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The step height of Step Height Entity Attribute ({@link AddedAttributes}). The library adds it in {@code Entity.maxUpStep}, which a living entity of 1.21.1
 * no longer asks: it has its own.
 */
@OnlyWithMod("step_height_entity_attribute")
@Mixin(LivingEntity.class)
public abstract class LivingEntityAddedStepHeightFabricMixin {
    @ModifyReturnValue(method = "maxUpStep", at = @At("RETURN"), require = 0)
    private float legacyconnector$addedStepHeight(float height) {
        return (float) AddedAttributes.STEP_HEIGHT.add((LivingEntity) (Object) this, height);
    }
}
