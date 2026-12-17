package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import org.kylepitcock.legacyconnector.v1_20_1.SideBySideRegistry1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A side-by-side copy's attributes for an entity type of its native build (the copy's holder resolves to the native build's type) would make the native
 * build's own {@code put} fail as "Duplicate DefaultAttributes entry"; the native build's attributes are the ones kept.
 */
@Mixin(EntityAttributeCreationEvent.class)
public abstract class EntityAttributeCreationSideBySideMixin {
    @Inject(method = "put", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$sideBySideAttributes(EntityType<? extends LivingEntity> entity, AttributeSupplier map, CallbackInfo ci) {
        if (entity != null && SideBySideRegistry1201.copyCallerLeavesOut(BuiltInRegistries.ENTITY_TYPE.getKey(entity))) ci.cancel();
    }
}
