package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import org.kylebeep.legacyconnector.v1_17_1.migrate.Goals1171;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/** The game's goals, which count in halves since 1.18, inside the {@code tick()} of a mod's own selector ({@link Goals1171#tickOwn}). */
@Mixin(WrappedGoal.class)
public abstract class WrappedGoalOwnTick1171Mixin {
    @Shadow @Final private Goal goal;
    @Unique private boolean legacyconnector$askedLast;

    @WrapMethod(method = "canUse")
    private boolean legacyconnector$everyOtherTime(Operation<Boolean> original) {
        legacyconnector$askedLast = Goals1171.mayAsk(goal, legacyconnector$askedLast);
        return legacyconnector$askedLast && original.call();
    }

    @WrapMethod(method = "canContinueToUse")
    private boolean legacyconnector$goesOn(Operation<Boolean> original) {
        return Goals1171.goesOnUnasked(goal) || original.call();
    }

    @WrapMethod(method = "tick")
    private void legacyconnector$waits(Operation<Void> original) {
        if (!Goals1171.waits(goal)) original.call();
    }
}
