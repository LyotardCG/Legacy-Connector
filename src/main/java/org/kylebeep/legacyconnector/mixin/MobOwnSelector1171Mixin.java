package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import org.kylebeep.legacyconnector.v1_17_1.migrate.Goals1171;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** {@code Mob.serverAiStep} of 1.17.1 and older called {@code tick()} of both selectors every tick: still so for a mod's own selector ({@link Goals1171#ticksItself}). */
@Mixin(Mob.class)
public abstract class MobOwnSelector1171Mixin {
    @WrapOperation(method = "serverAiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ai/goal/GoalSelector;tick()V"))
    private void legacyconnector$ownPass(GoalSelector selector, Operation<Void> original) {
        if (Goals1171.ticksItself(selector)) Goals1171.tickOwn(selector, false);
        else original.call(selector);
    }

    @WrapOperation(method = "serverAiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ai/goal/GoalSelector;tickRunningGoals(Z)V"))
    private void legacyconnector$ownTickBetween(GoalSelector selector, boolean all, Operation<Void> original) {
        if (Goals1171.ticksItself(selector)) Goals1171.tickOwn(selector, true);
        else original.call(selector, all);
    }
}
