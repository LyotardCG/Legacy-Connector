package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

/**
 * 1.20.1's {@code AttackDamageMobEffect} (strength / weakness), removed in 1.21: its attribute modifiers were worth {@code multiplier * (amplifier + 1)},
 * whatever amount the {@code addAttributeModifier} call gave. 1.21.1 scales the registered amount by the level itself, so a modifier added to this effect
 * is registered with the multiplier as its amount ({@link HolderCompat#addEffectModifier}) and reads back the same value.
 */
public class LegacyAttackDamageMobEffect extends MobEffect {
    protected final double multiplier;

    protected LegacyAttackDamageMobEffect(MobEffectCategory category, int color, double multiplier) {
        super(category, color);
        this.multiplier = multiplier;
    }

    /** 1.20.1 {@code getAttributeModifierValue}: the multiplier times the level. */
    public double getAttributeModifierValue(int amplifier, AttributeModifier modifier) {
        return this.multiplier * (amplifier + 1);
    }

    /** The amount a modifier of this effect is registered with (1.21.1 multiplies it by the level). */
    double legacyModifierAmount() {
        return this.multiplier;
    }
}
