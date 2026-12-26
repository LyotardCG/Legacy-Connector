package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A saved entity that is a copy of the game's own, whose mod has it switched off now: rewritten before the game asks for its type (compat/backport). */
@Mixin(EntityType.class)
public abstract class EntityTypeBackportsMixin {
    @Inject(method = "create(Lnet/minecraft/nbt/CompoundTag;Lnet/minecraft/world/level/Level;)Ljava/util/Optional;", at = @At("HEAD"))
    private static void legacyconnector$backports(CompoundTag tag, Level level, CallbackInfoReturnable<Optional<Entity>> cir) {
        org.kylebeep.legacyconnector.compat.backport.BackportEntities.creating(tag, level);
    }

    @ModifyExpressionValue(method = "by(Lnet/minecraft/nbt/CompoundTag;)Ljava/util/Optional;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/nbt/CompoundTag;getString(Ljava/lang/String;)Ljava/lang/String;"))
    private static String legacyconnector$backportId(String id) {
        return org.kylebeep.legacyconnector.compat.backport.BackportEntities.id(id);
    }
}
