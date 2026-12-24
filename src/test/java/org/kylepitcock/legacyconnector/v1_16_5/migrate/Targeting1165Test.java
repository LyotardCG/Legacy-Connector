package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.function.Predicate;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import org.junit.jupiter.api.Test;

/** 1.16's {@code EntityPredicate} switches stay apart (1.17 folded them into one combat flag). */
class Targeting1165Test {
    @Test
    void eachSwitchIsItsOwn() {
        TargetingConditions plain = Misc1165.targeting();
        Targeting1165 t = assertInstanceOf(Targeting1165.class, Targeting1165.allowSameTeam(plain));
        assertSame(plain, t, "1.16 builders set the switch on the same object");
        assertTrue(t.allowsSameTeam());
        assertFalse(t.allowsInvulnerable());
        assertFalse(t.allowsNonAttackable());
        Targeting1165.allowInvulnerable(t);
        assertTrue(t.allowsInvulnerable());
        assertFalse(t.allowsNonAttackable());
    }

    @Test
    void copyKeepsSwitchesAndSettings() {
        Predicate<LivingEntity> selector = e -> true;
        TargetingConditions t = Targeting1165.allowNonAttackable(Misc1165.targeting().range(8).ignoreLineOfSight().selector(selector));
        Targeting1165 c = assertInstanceOf(Targeting1165.class, t.copy());
        assertTrue(c.allowsNonAttackable());
        assertFalse(c.allowsSameTeam());
        TargetingConditions plain = TargetingConditions.forCombat();
        Mobs1165.copySettings(c, plain);
        assertTrue(plain.copy() != null);
    }

    @Test
    void modernConditionsBecomeLegacyOnes() {
        Targeting1165 fromNonCombat = assertInstanceOf(Targeting1165.class, Targeting1165.allowSameTeam(TargetingConditions.forNonCombat().range(4)));
        assertTrue(fromNonCombat.allowsInvulnerable() && fromNonCombat.allowsNonAttackable(), "1.17's non-combat flag skipped all three checks");
        Targeting1165 fromCombat = assertInstanceOf(Targeting1165.class, Targeting1165.allowSameTeam(TargetingConditions.forCombat()));
        assertFalse(fromCombat.allowsInvulnerable() || fromCombat.allowsNonAttackable());
    }
}
