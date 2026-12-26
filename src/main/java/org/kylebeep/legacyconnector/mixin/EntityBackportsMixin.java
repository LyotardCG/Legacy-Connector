package org.kylebeep.legacyconnector.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** What a player carried as copies of the game's items (compat/backport). Every other entity passes {@code EntityType.create}. */
@Mixin(Entity.class)
public abstract class EntityBackportsMixin {
    @Inject(method = "load", at = @At("HEAD"))
    private void legacyconnector$backports(CompoundTag tag, CallbackInfo ci) {
        if ((Object) this instanceof ServerPlayer player) org.kylebeep.legacyconnector.compat.backport.BackportItems.player(tag, player.registryAccess());
    }
}
