package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * An entity does not mount itself. The game refuses a vehicle that rides the entity, however far up, but not the entity itself, and an entity that is its own passenger
 * never finishes listing its passengers: the server ends with a StackOverflowError. A mod's grab attack on "the nearest entity" found the attacker (#726).
 */
@Mixin(Entity.class)
public abstract class EntityRidesItselfMixin {
    @Inject(method = "startRiding(Lnet/minecraft/world/entity/Entity;Z)Z", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$notItself(Entity vehicle, boolean force, CallbackInfoReturnable<Boolean> cir) {
        if (vehicle == (Object) this) cir.setReturnValue(false);
    }
}
