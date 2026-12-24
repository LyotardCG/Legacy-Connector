package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.world.entity.ai.attributes.AttributeModifier;

/**
 * Implemented by a mod effect class that overrides 1.20.1's {@code MobEffect.getAttributeModifierValue(amplifier, modifier)} (forward/1.20.1/mc-bridges.tsv):
 * the amount of each of its attribute modifiers at a level. 1.21.1 scales its templates itself; MobEffectLegacyModifierValue1201Mixin asks the override.
 */
public interface LegacyEffectModifierValue {
    double getAttributeModifierValue(int amplifier, AttributeModifier modifier);

    /** The modifier at {@code amplifier}, the amount from the override, given the template's base modifier as 1.20.1 did. */
    static AttributeModifier create(Object effect, net.minecraft.world.effect.MobEffect.AttributeTemplate template, int amplifier) {
        if (!(effect instanceof LegacyEffectModifierValue legacy)) return template.create(amplifier);
        AttributeModifier base = new AttributeModifier(template.id(), template.amount(), template.operation());
        return new AttributeModifier(template.id(), legacy.getAttributeModifierValue(amplifier, base), template.operation());
    }
}
