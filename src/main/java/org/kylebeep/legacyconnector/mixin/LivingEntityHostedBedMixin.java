package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.kylebeep.legacyconnector.core.HostedBeds;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A sleeper gets up from a legacy mod's bed, whose direction is no block state property ({@link HostedBeds#leave}). */
@Mixin(LivingEntity.class)
public abstract class LivingEntityHostedBedMixin {
    @Inject(method = "stopSleeping", at = @At("HEAD"))
    private void legacyconnector$leaveHostedBed(CallbackInfo ci) {
        HostedBeds.leave((LivingEntity) (Object) this);
    }
}
