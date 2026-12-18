package org.kylepitcock.legacyconnector.v1_7_10.bridge;

import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Worn 1.7.10 armor keeps its own damage rule. Forge 1.7.10 took a flat 4% of the damage per armor point from each worn piece
 * ({@code ISpecialArmor.ArmorProperties.ApplyArmor}: pieces add up, 25 points absorb everything, a piece absorbs at most what its durability
 * allows) while the current game caps the armor attribute at 30 and lets big hits through
 * ({@code damage * (1 - clamp(armor - damage / (2 + toughness / 4), armor / 5, 20) / 25)}). A boss hitting for 350 against a set of 42
 * points was survivable in 1.7.10 and kills in one hit under the current formula.
 * <p>
 * The legacy pieces' share is worked out by {@code ApplyArmor} on the incoming damage ({@link EventBridge1710}); this class takes the
 * same pieces out of the current formula, which then only sees the armor the legacy pieces did not bring (a modern piece in a mixed set,
 * modifiers of other mods). Native armor and entities without legacy armor are not touched.
 */
public final class LegacyArmor1710 {
    private LegacyArmor1710() {}

    /** Damage left after plain 1.7.10 armor of {@code points} (the vanilla 1.7.10 rule, {@code EntityLivingBase.applyArmorCalculations}). */
    public static float afterPoints(float damage, int points) {
        return damage * (25 - Math.min(25, Math.max(0, points))) / 25.0F;
    }

    /**
     * Forge 1.20.1 has no damage container: the game applies the armor formula to the amount LivingHurtEvent leaves. Scale that amount so
     * the formula's result matches the formula run with only the armor points the legacy pieces did not bring.
     * shortcut: the formula is not linear in damage, so the scale factor is taken at {@code amount} (exact for toughness 0 sets below the
     * cap), upgrade if Forge gets a pre-armor damage hook.
     */
    static float excludeFromModernArmor(float amount, LivingEntity living) {
        AttributeInstance armor = living.getAttribute(Attributes.ARMOR);
        if (armor == null || amount <= 0.0F) return amount;
        float full = (float) armor.getValue();
        float legacy = 0.0F;
        for (var slot : new net.minecraft.world.entity.EquipmentSlot[] {net.minecraft.world.entity.EquipmentSlot.HEAD,
                net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET}) {
            var stack = living.getItemBySlot(slot);
            if (stack.getItem() instanceof org.kylepitcock.legacyconnector.v1_7_10.adapter.LegacyItemAdapter
                    && stack.getItem() instanceof net.minecraft.world.item.ArmorItem piece) legacy += piece.getDefense();
        }
        if (legacy <= 0.0F || full <= 0.0F) return amount;
        float toughness = (float) living.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
        float withAll = CombatRules.getDamageAfterAbsorb(amount, full, toughness);
        if (withAll <= 0.0F) return amount;
        float modernOnly = CombatRules.getDamageAfterAbsorb(amount, Math.max(0.0F, full - legacy), toughness);
        return amount * modernOnly / withAll;
    }
}
