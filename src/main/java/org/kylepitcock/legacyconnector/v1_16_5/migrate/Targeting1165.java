package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;

/**
 * 1.16's {@code EntityPredicate} ({@code new EntityPredicate()}): 1.17 folded its three switches {@code allowInvulnerable}, {@code allowSameTeam}
 * ({@code friendlyFire}) and {@code allowNonAttackable} ({@code skipAttackChecks}) into one combat flag, and its combat test also refuses every target
 * on peaceful when there is no attacker. This keeps the switches apart and tests as 1.16's {@code canTarget} did: the attacker itself, a spectator,
 * a dead target, an invulnerable target (unless allowed) and the selector refuse; with an attacker, {@code canAttack}/{@code canAttackType} (unless
 * non-attackable targets are allowed), the same team (unless allowed), the range scaled by the target's visibility and the mob's line of sight.
 * Not kept: 1.21's {@code canAttack} also refuses a player target on peaceful, which 1.16's did not.
 */
public class Targeting1165 extends TargetingConditions {
    private boolean allowInvulnerable;
    private boolean allowSameTeam;
    private boolean allowNonAttackable;
    private double range = -1.0;
    private boolean checkLineOfSight = true;
    private boolean testInvisible = true;
    @Nullable
    private Predicate<LivingEntity> selector;

    public Targeting1165() {
        super(true);
    }

    /** {@code allowInvulnerable()}, {@code allowSameTeam()}, {@code allowNonAttackable()}: on 1.16 conditions, or on 1.17 ones (DEFAULT, a vanilla copy). */
    public static TargetingConditions allowInvulnerable(TargetingConditions conditions) {
        Targeting1165 t = of(conditions);
        t.allowInvulnerable = true;
        return t;
    }

    public static TargetingConditions allowSameTeam(TargetingConditions conditions) {
        Targeting1165 t = of(conditions);
        t.allowSameTeam = true;
        return t;
    }

    public static TargetingConditions allowNonAttackable(TargetingConditions conditions) {
        Targeting1165 t = of(conditions);
        t.allowNonAttackable = true;
        return t;
    }

    /** These conditions, or 1.16 conditions with the range, sight, invisibility test and selector of 1.17 ones (their combat flag set both switches). */
    private static Targeting1165 of(TargetingConditions conditions) {
        if (conditions instanceof Targeting1165 t) return t;
        Targeting1165 t = new Targeting1165();
        Mobs1165.copySettings(conditions, t);
        if (!Mobs1165.isCombat(conditions)) {
            t.allowInvulnerable = true;
            t.allowSameTeam = true;
            t.allowNonAttackable = true;
        }
        return t;
    }

    @Override
    public TargetingConditions copy() {
        Targeting1165 t = new Targeting1165();
        t.allowInvulnerable = allowInvulnerable;
        t.allowSameTeam = allowSameTeam;
        t.allowNonAttackable = allowNonAttackable;
        t.range(range);
        if (!checkLineOfSight) t.ignoreLineOfSight();
        if (!testInvisible) t.ignoreInvisibilityTesting();
        t.selector(selector);
        return t;
    }

    @Override
    public TargetingConditions range(double distance) {
        range = distance;
        return super.range(distance);
    }

    @Override
    public TargetingConditions ignoreLineOfSight() {
        checkLineOfSight = false;
        return super.ignoreLineOfSight();
    }

    @Override
    public TargetingConditions ignoreInvisibilityTesting() {
        testInvisible = false;
        return super.ignoreInvisibilityTesting();
    }

    @Override
    public TargetingConditions selector(@Nullable Predicate<LivingEntity> customPredicate) {
        selector = customPredicate;
        return super.selector(customPredicate);
    }

    @Override
    public boolean test(@Nullable LivingEntity attacker, LivingEntity target) {
        if (attacker == target || target.isSpectator() || !target.isAlive()) return false;
        if (!allowInvulnerable && target.isInvulnerable()) return false;
        if (selector != null && !selector.test(target)) return false;
        if (attacker != null) {
            if (!allowNonAttackable && (!canAttack(attacker, target) || !attacker.canAttackType(target.getType()))) return false;
            if (!allowSameTeam && attacker.isAlliedTo(target)) return false;
            if (range > 0.0) {
                double visibility = testInvisible ? target.getVisibilityPercent(attacker) : 1.0;
                double reach = Math.max(range * visibility, 2.0);
                if (attacker.distanceToSqr(target.getX(), target.getY(), target.getZ()) > reach * reach) return false;
            }
            if (checkLineOfSight && attacker instanceof Mob mob && !mob.getSensing().hasLineOfSight(target)) return false;
        }
        return true;
    }

    /**
     * 1.16's {@code LivingEntity.canAttack(LivingEntity)} answered true and left an invulnerable target to the {@code allowInvulnerable} switch (above);
     * 1.17 added the target's invulnerability to it ({@code canBeSeenAsEnemy}). So the mob's own answer (its overrides, 1.21's checks) is asked with
     * the target's invulnerable flag (a plain field, never synced) cleared for the call.
     */
    static boolean canAttack(LivingEntity attacker, LivingEntity target) {
        if (!(boolean) INVULNERABLE.get(target)) return attacker.canAttack(target);
        INVULNERABLE.set(target, false);
        try {
            return attacker.canAttack(target);
        } finally {
            INVULNERABLE.set(target, true);
        }
    }

    /** {@code Entity.invulnerable}, the field (a mod may override {@code isInvulnerable()}). */
    private static final java.lang.invoke.VarHandle INVULNERABLE;

    static {
        try {
            INVULNERABLE = java.lang.invoke.MethodHandles.privateLookupIn(net.minecraft.world.entity.Entity.class, java.lang.invoke.MethodHandles.lookup())
                    .findVarHandle(net.minecraft.world.entity.Entity.class, "invulnerable", boolean.class);
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    boolean allowsInvulnerable() {
        return allowInvulnerable;
    }

    boolean allowsSameTeam() {
        return allowSameTeam;
    }

    boolean allowsNonAttackable() {
        return allowNonAttackable;
    }
}
