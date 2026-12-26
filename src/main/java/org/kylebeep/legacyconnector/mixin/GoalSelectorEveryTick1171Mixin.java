package org.kylebeep.legacyconnector.mixin;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import org.kylebeep.legacyconnector.v1_17_1.migrate.Goals1171;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The ticks between two full goal passes ({@code tickRunningGoals(false)}, 1.18+): goals of mods up to 1.17.1 are stopped, chosen and started there too, by the
 * steps of {@code GoalSelector.tick}, before the running ones tick ({@link Goals1171}). Every other goal is left alone.
 * A mod's own selector class is ticked by {@code MobOwnSelector1171Mixin}.
 */
@Mixin(GoalSelector.class)
public abstract class GoalSelectorEveryTick1171Mixin {
    @Shadow @Final private static WrappedGoal NO_GOAL;
    @Shadow @Final private Map<Goal.Flag, WrappedGoal> lockedFlags;
    @Shadow @Final private Set<WrappedGoal> availableGoals;
    @Shadow @Final private EnumSet<Goal.Flag> disabledFlags;

    @Inject(method = "tickRunningGoals", at = @At("HEAD"))
    private void legacyconnector$askEveryTick(boolean tickAllRunning, CallbackInfo ci) {
        if (!tickAllRunning && !Goals1171.ticksItself((GoalSelector) (Object) this)) Goals1171.askBetween(availableGoals, lockedFlags, disabledFlags, NO_GOAL);
    }
}
