package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import org.kylebeep.legacyconnector.v1_15_2.migrate.OwnAttributes1152;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** An entity keeps the attribute map a mod of up to 1.15.2 filled in {@code EntityConstructing}, before the constructor makes one. */
@Mixin(LivingEntity.class)
public abstract class EarlyAttributeMap1152Mixin {
    @ModifyExpressionValue(method = "<init>", at = @At(value = "NEW", target = "net/minecraft/world/entity/ai/attributes/AttributeMap"))
    private AttributeMap legacyconnector$earlyMap(AttributeMap made) {
        return OwnAttributes1152.take((LivingEntity) (Object) this, made);
    }
}
