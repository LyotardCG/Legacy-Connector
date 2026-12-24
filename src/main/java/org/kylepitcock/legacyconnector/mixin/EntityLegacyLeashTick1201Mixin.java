package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Leashable;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyLeashTicker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 1.20.1 mobs ticked their lead in {@code Mob.tickLeash()}, which mods override for their own leash behaviour. 1.21.1 ticks it in
 * {@code Leashable.tickLeash(entity)}; a mob whose class overrides the 1.20.1 method (it implements {@link LegacyLeashTicker}) runs its own
 * method there, and its {@code super.tickLeash()} runs 1.21.1's leash tick.
 */
@Mixin(Entity.class)
public abstract class EntityLegacyLeashTick1201Mixin {
    @WrapOperation(method = "baseTick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Leashable;tickLeash(Lnet/minecraft/world/entity/Entity;)V"))
    private void legacyconnector$legacyLeashTick(Entity entity, Operation<Void> original) {
        if (entity instanceof LegacyLeashTicker legacy) legacy.tickLeash();
        else original.call(entity);
    }
}
