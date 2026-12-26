package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.entity.Entity;
import org.kylebeep.legacyconnector.v1_18_2.migrate.RiderControl1182;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The server moves a 1.13 to 1.18.2 mod's mob whose rider may not steer it ({@link RiderControl1182}). */
@Mixin(Entity.class)
public abstract class EntityRiderControl1182Mixin {
    @Inject(method = "isControlledByLocalInstance", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$rider(CallbackInfoReturnable<Boolean> cir) {
        Entity self = (Entity) (Object) this;
        if (RiderControl1182.refusesRider(self)) cir.setReturnValue(self.isEffectiveAi());
    }
}
