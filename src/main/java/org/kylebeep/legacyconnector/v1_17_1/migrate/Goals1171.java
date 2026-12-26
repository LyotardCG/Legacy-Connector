package org.kylebeep.legacyconnector.v1_17_1.migrate;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.world.entity.ai.goal.DolphinJumpGoal;
import net.minecraft.world.entity.ai.goal.FollowFlockLeaderGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.LlamaFollowCaravanGoal;
import net.minecraft.world.entity.ai.goal.MoveToBlockGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.StrollThroughVillageGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;

/**
 * The goals of mods up to 1.17.1. There {@code Mob.serverAiStep} ran both goal selectors in full every tick: every goal was asked {@code canUse} or
 * {@code canContinueToUse} and every running one ticked. Since 1.18 a mob does that every other tick; between, only running goals that answer
 * {@code requiresUpdateEveryTick} are ticked, and the game's own goals halve their numbers ({@code reducedTickDelay}, {@code adjustedTickDelay}). A mod's goal
 * that counts ticks or draws a random number per tick took twice as long. The loader gives such goals {@code requiresUpdateEveryTick} (true) and marks those
 * with a {@code canUse} of their own ({@link EveryTick}); {@code GoalSelectorEveryTick1171Mixin} asks the marked ones in the ticks between as well.
 */
public final class Goals1171 {
    private Goals1171() {}

    /** A goal class of a mod up to 1.17.1 with its own {@code canUse}. */
    public interface EveryTick {}

    /** {@code requiresUpdateEveryTick()} of a mod's goal (mc-defaults.tsv). */
    public static boolean everyTick(Object goal) {
        return true;
    }

    /**
     * Whether the goal is asked in the ticks between too. Not one that extends a game goal whose own {@code canUse} or {@code canContinueToUse} counts in halves
     * (every caller of {@code Goal.reducedTickDelay} in 1.21.1 that a mod can extend): a mod's override mostly calls it, and asked every tick it would come twice
     * as often as in 1.17.1. Such a goal is ticked every tick and asked every other.
     */
    public static boolean askedEveryTick(Goal goal) {
        return goal instanceof EveryTick && !countsInHalves(goal);
    }

    /**
     * A game goal, or one on top of it, whose {@code canUse} or {@code canContinueToUse} counts in halves. A mod's goal that holds such a goal in a field and hands
     * the questions on is not seen: it is asked every tick and the inner one then comes twice as often (no local mod does that).
     */
    static boolean countsInHalves(Goal goal) {
        return goal instanceof TargetGoal || goal instanceof RandomStrollGoal || goal instanceof MoveToBlockGoal || goal instanceof TemptGoal
                || goal instanceof LeapAtTargetGoal || goal instanceof StrollThroughVillageGoal || goal instanceof DolphinJumpGoal
                || goal instanceof LlamaFollowCaravanGoal || goal instanceof FollowFlockLeaderGoal;
    }

    // ---- a mod's own GoalSelector -------------------------------------------------------------------------------------------------------------

    /**
     * Whether a selector is a mod's own class (up to 1.17.1) with a {@code tick()} of its own. It may keep its own locks and disabled flags, which the game's
     * fields do not show, so nothing is started from outside: its {@code tick()} runs every tick as it did then ({@link #tickOwn}).
     */
    public static boolean ticksItself(GoalSelector selector) {
        return selector.getClass() != GoalSelector.class && OWN_TICK.get(selector.getClass());
    }

    private static final ClassValue<Boolean> OWN_TICK = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            return switch (org.kylebeep.legacyconnector.util.LegacyCallers.writtenFor(type)) {
                case "1.13.2", "1.14.4", "1.15.2", "1.16.5", "1.17.1" -> declaresTick(type);
                default -> false;
            };
        }
    };

    static boolean declaresTick(Class<?> type) {
        for (Class<?> c = type; c != null && c != GoalSelector.class; c = c.getSuperclass()) {
            if (org.kylebeep.legacyconnector.v1_20_1.migrate.OwnMethods1201.declared(c, "tick", void.class) != null) return true;
        }
        return false;
    }

    private static Thread ownTick;
    private static boolean between;

    /**
     * The selector's own {@code tick()}, in a full pass or in the tick between two. The game's goals in it still count for half as many ticks, so
     * {@code WrappedGoalOwnTick1171Mixin} asks those every other time and leaves the running ones that want no update every tick alone in the ticks between.
     */
    public static void tickOwn(GoalSelector selector, boolean betweenPasses) {
        Thread thread = ownTick;
        boolean was = between;
        ownTick = Thread.currentThread();
        between = betweenPasses;
        try {
            selector.tick();
        } finally {
            ownTick = thread;
            between = was;
        }
    }

    /** {@code canUse} of a goal in such a tick: false when it is not its turn. {@code askedLast}: whether the time before was. */
    public static boolean mayAsk(Goal goal, boolean askedLast) {
        return !askedLast || !halvedInOwnTick(goal);
    }

    /** Whether the goal is a halved one and a selector's own tick is running. */
    public static boolean halvedInOwnTick(Goal goal) {
        return ownTick != null && ownTick == Thread.currentThread() && countsInHalves(goal);
    }

    /** {@code canContinueToUse}: a halved goal goes on unasked between two passes. */
    public static boolean goesOnUnasked(Goal goal) {
        return between && halvedInOwnTick(goal);
    }

    /** {@code tick}: between two passes only for goals that want it, as {@code tickRunningGoals(false)}. */
    public static boolean waits(Goal goal) {
        return between && ownTick == Thread.currentThread() && !goal.requiresUpdateEveryTick();
    }

    /**
     * {@code GoalSelector.tick} up to the ticking, for the marked goals alone and by the same steps: stop what may not go on, free its flags, start what may
     * run and takes its flags from goals that let it. A goal of the game that loses a flag to such a goal stops, as it did when all were asked together. One that
     * waits for the same flag with a smaller number is asked first, else the mod's goal would start for this one tick; not one that counts in halves, before
     * which that can still happen.
     */
    public static void askBetween(Set<WrappedGoal> goals, Map<Goal.Flag, WrappedGoal> locked, EnumSet<Goal.Flag> disabled, WrappedGoal none) {
        boolean any = false;
        for (WrappedGoal goal : goals) {
            if (!askedEveryTick(goal.getGoal())) continue;
            any = true;
            if (goal.isRunning() && (anyDisabled(goal, disabled) || !goal.canContinueToUse())) goal.stop();
        }
        if (!any) return;
        locked.entrySet().removeIf(e -> !e.getValue().isRunning());
        for (WrappedGoal goal : goals) {
            if (goal.isRunning() || !askedEveryTick(goal.getGoal()) || anyDisabled(goal, disabled) || !takesAllFlags(goal, locked, none)) continue;
            for (WrappedGoal other : goals) {
                if (other.getPriority() < goal.getPriority() && !other.isRunning() && ofTheGame(other.getGoal()) && !countsInHalves(other.getGoal()) && shareAFlag(other, goal)
                        && !anyDisabled(other, disabled) && takesAllFlags(other, locked, none) && other.canUse()) start(other, locked, none);
            }
            if (takesAllFlags(goal, locked, none) && goal.canUse()) start(goal, locked, none);
        }
    }

    private static void start(WrappedGoal goal, Map<Goal.Flag, WrappedGoal> locked, WrappedGoal none) {
        for (Goal.Flag flag : goal.getFlags()) {
            locked.getOrDefault(flag, none).stop();
            locked.put(flag, goal);
        }
        goal.start();
    }

    private static boolean ofTheGame(Goal goal) {
        return goal.getClass().getName().startsWith("net.minecraft.");
    }

    private static boolean shareAFlag(WrappedGoal a, WrappedGoal b) {
        for (Goal.Flag flag : a.getFlags()) if (b.getFlags().contains(flag)) return true;
        return false;
    }

    private static boolean anyDisabled(WrappedGoal goal, EnumSet<Goal.Flag> disabled) {
        for (Goal.Flag flag : goal.getFlags()) if (disabled.contains(flag)) return true;
        return false;
    }

    private static boolean takesAllFlags(WrappedGoal goal, Map<Goal.Flag, WrappedGoal> locked, WrappedGoal none) {
        for (Goal.Flag flag : goal.getFlags()) if (!locked.getOrDefault(flag, none).canBeReplacedBy(goal)) return false;
        return true;
    }
}
