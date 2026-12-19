package org.kylepitcock.legacyconnector.forge;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.CoremodSitesGame1122;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSitesWorld;

/**
 * 1.20.1 form of the melee and protection sites of EnchantmentHelperLegacyHookMixin (1.7.10) and EnchantmentHelperGame1122Mixin (1.12.2):
 * 1.21's EnchantmentHelper.modifyDamage/modifyKnockback/getDamageProtection have no counterpart here, so the bonuses are answered where
 * Player.attack and Mob.doHurtTarget ask for them (getDamageBonus, getKnockbackBonus) and where LivingEntity asks for the armour's protection.
 * The helpers take (base, total): base 0 makes the total the bonus, which is what the legacy hooks returned.
 */
public final class AttackEnchantHooks {
    private AttackEnchantHooks() {}

    private static DamageSource melee(LivingEntity attacker) {
        return attacker instanceof Player p ? attacker.damageSources().playerAttack(p) : attacker.damageSources().mobAttack(attacker);
    }

    public static float damageBonus(LivingEntity attacker, ItemStack tool, Entity target, float bonus) {
        boolean legacy = CoremodSitesWorld.MELEE_BONUS.listed() || CoremodSitesWorld.MELEE_BONUS_LIVING.listed();
        if (!legacy && !CoremodSitesGame1122.CREATURE_DAMAGE.listed()) return bonus;
        DamageSource source = melee(attacker);
        if (legacy) bonus = CoremodSitesWorld.meleeDamage(target, source, 0, bonus);
        if (CoremodSitesGame1122.CREATURE_DAMAGE.listed()) bonus = CoremodSitesGame1122.creatureDamage(tool, target, source, bonus);
        return bonus;
    }

    public static int knockback(LivingEntity attacker, Entity target, int levels) {
        if (!CoremodSitesWorld.MELEE_KNOCKBACK.listed()) return levels;
        return Math.round(CoremodSitesWorld.meleeKnockback(target, melee(attacker), 0, levels));
    }

    public static int protection(LivingEntity entity, DamageSource source, int points) {
        if (!CoremodSitesWorld.ARMOR_PROTECTION.listed() && !CoremodSitesGame1122.PROTECTION.listed()) return points;
        float total = points;
        if (CoremodSitesWorld.ARMOR_PROTECTION.listed()) total = CoremodSitesWorld.armorProtection(entity, source, total);
        if (CoremodSitesGame1122.PROTECTION.listed()) total = CoremodSitesGame1122.protection(entity, source, total);
        return Math.round(total);
    }
}
