package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.entity.Entity;
import org.kylebeep.legacyconnector.v1_19_2.migrate.WaterMounts1192;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A living mount of a 1.13.2 to 1.19.2 mod lets its rider go under water unless the mod says otherwise ({@link WaterMounts1192}); no other mount changes. */
@Mixin(Entity.class)
public abstract class EntityWaterMountLegacy1192Mixin {
    @Inject(method = "dismountsUnderwater", at = @At("RETURN"), cancellable = true, require = 0)
    private void legacyconnector$oldLivingMount(CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && WaterMounts1192.letsGo((Entity) (Object) this)) cir.setReturnValue(true);
    }
}
