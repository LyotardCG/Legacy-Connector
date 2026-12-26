package org.kylebeep.legacyconnector.mixin;

import java.util.function.Function;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import org.kylebeep.legacyconnector.v1_20_1.migrate.DamageRules1201;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** When a legacy mod's mob panics ({@link DamageRules1201#panics}). */
@Mixin(PanicGoal.class)
public abstract class PanicGoalOldRule1201Mixin {
    @Shadow @Final protected PathfinderMob mob;
    @Shadow @Final private Function<PathfinderMob, TagKey<DamageType>> panicCausingDamageTypes;

    @Inject(method = "shouldPanic", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$oldRule(CallbackInfoReturnable<Boolean> cir) {
        Boolean old = DamageRules1201.panics(mob, panicCausingDamageTypes.apply(mob));
        if (old != null) cir.setReturnValue(old);
    }
}
