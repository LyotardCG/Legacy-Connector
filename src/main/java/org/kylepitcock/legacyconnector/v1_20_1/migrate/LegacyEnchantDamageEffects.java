package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/**
 * Implemented by a mod entity class that overrides 1.20.1's {@code Entity.doEnchantDamageEffects(attacker, target)} (forward/1.20.1/mc-bridges.tsv): what a
 * mob's melee hit does after the damage (a slime that teleports what it hits). 1.21.1 calls {@code EnchantmentHelper.doPostAttackEffects} there instead;
 * the melee mixins ask the override in its place, and the override's own super call runs those effects with the hit's damage source.
 */
public interface LegacyEnchantDamageEffects {
    void doEnchantDamageEffects(LivingEntity attacker, Entity target);

    /** The damage source of the melee hit whose post-attack effects the override is running (its super call uses it). */
    ThreadLocal<DamageSource> HIT = new ThreadLocal<>();

    /** In place of {@code EnchantmentHelper.doPostAttackEffects(level, target, source)} after a melee hit of {@code attacker}. */
    static void postAttack(Object attacker, ServerLevel level, Entity target, DamageSource source) {
        if (!(attacker instanceof LegacyEnchantDamageEffects legacy) || !(attacker instanceof LivingEntity living)) {
            EnchantmentHelper.doPostAttackEffects(level, target, source);
            return;
        }
        DamageSource before = HIT.get();
        HIT.set(source);
        try {
            legacy.doEnchantDamageEffects(living, target);
        } finally {
            HIT.set(before);
        }
    }
}
