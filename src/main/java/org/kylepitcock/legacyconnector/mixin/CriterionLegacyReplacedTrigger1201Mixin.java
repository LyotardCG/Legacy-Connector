package org.kylepitcock.legacyconnector.mixin;

import com.mojang.serialization.Codec;
import net.minecraft.advancements.Criterion;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.advancements.CriterionTriggerInstance;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.MiscCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A criterion of a vanilla trigger type a 1.20.1 mod replaced through the {@code CriteriaTriggers} field (a trigger with more conditions on the same
 * type) reads its conditions through the replacement and listens to it, as in 1.20.1 ({@code MiscCompat.replacedTrigger},
 * {@code MiscCompat.replacementConditions}); other criteria are untouched.
 */
@Mixin(Criterion.class)
public abstract class CriterionLegacyReplacedTrigger1201Mixin {
    @Inject(method = "criterionCodec", at = @At("HEAD"), cancellable = true, require = 0)
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void legacyconnector$replacedTrigger(CriterionTrigger<?> trigger, CallbackInfoReturnable<Codec<?>> cir) {
        CriterionTrigger replacement = MiscCompat.replacedTrigger(trigger);
        if (replacement == trigger) return;
        Codec conditions = MiscCompat.replacementConditions(replacement);
        cir.setReturnValue(conditions.xmap(instance -> new Criterion(replacement, (CriterionTriggerInstance) instance),
                criterion -> ((Criterion) criterion).triggerInstance()));
    }
}
