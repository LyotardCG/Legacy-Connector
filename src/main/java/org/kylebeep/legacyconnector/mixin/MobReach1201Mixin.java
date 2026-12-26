package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.kylebeep.legacyconnector.v1_20_1.migrate.HitRules1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A legacy mod's mob reaches as far as up to 1.20.1 ({@link HitRules1201#withinReach}): the attack of mobs with a brain, and a slime's touch. */
@Mixin(Mob.class)
public abstract class MobReach1201Mixin {
    @Inject(method = "isWithinMeleeAttackRange", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$oldReach(LivingEntity target, CallbackInfoReturnable<Boolean> cir) {
        Boolean within = HitRules1201.withinReach((Mob) (Object) this, target);
        if (within != null) cir.setReturnValue(within);
    }
}
