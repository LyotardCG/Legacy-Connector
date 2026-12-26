package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.entity.Entity;
import org.kylebeep.legacyconnector.v1_13_2.migrate.OldFields1132;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 1.13's {@code Entity.isImmuneToFire}: what a mod set for one entity goes before its type. Applied only with a 1.13.2 mod ({@code LegacyMixinPlugin}). */
@Mixin(Entity.class)
public abstract class EntityFireImmunity1132Mixin implements OldFields1132.OfEntity {
    @Unique
    private Boolean legacyconnector$immuneToFire;

    @Override
    public Boolean legacyconnector$immuneToFire() {
        return legacyconnector$immuneToFire;
    }

    @Override
    public void legacyconnector$setImmuneToFire(boolean immune) {
        legacyconnector$immuneToFire = immune;
    }

    @Inject(method = "fireImmune", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$ofThisEntity(CallbackInfoReturnable<Boolean> cir) {
        if (legacyconnector$immuneToFire != null) cir.setReturnValue(legacyconnector$immuneToFire);
    }
}
