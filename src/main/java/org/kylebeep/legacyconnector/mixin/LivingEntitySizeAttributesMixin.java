package org.kylebeep.legacyconnector.mixin;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import org.kylebeep.legacyconnector.core.SizeAttributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** An entity whose {@link SizeAttributes} changed takes its new size, where the game follows a changed maximum health; NeoForge has no event for it. */
@Mixin(LivingEntity.class)
public abstract class LivingEntitySizeAttributesMixin {
    @Inject(method = "onAttributeUpdated", at = @At("TAIL"))
    private void legacyconnector$sizeChanged(Holder<Attribute> attribute, CallbackInfo ci) {
        SizeAttributes.changed((LivingEntity) (Object) this, attribute);
    }
}
