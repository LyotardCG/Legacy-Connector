package org.kylebeep.legacyconnector.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import org.kylebeep.legacyconnector.v1_20_1.migrate.OldEntityTags;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Attributes, effects and equipment a mod wrote in the shape before 1.20.5 reach the entity ({@link OldEntityTags}), whoever loads it: spawner, structure, command, egg, code. */
@Mixin(Entity.class)
public abstract class EntityOldTagsMixin {
    @ModifyVariable(method = "load", at = @At("HEAD"), argsOnly = true)
    private CompoundTag legacyconnector$oldTags(CompoundTag tag) {
        return OldEntityTags.present(tag);
    }
}
