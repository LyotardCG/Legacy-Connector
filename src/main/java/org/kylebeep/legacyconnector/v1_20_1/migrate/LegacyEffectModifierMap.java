package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.util.Map;
import java.util.function.BiConsumer;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

/**
 * Implemented by a mod effect class that overrides 1.20.1's {@code MobEffect.getAttributeModifiers()} (forward/1.20.1/mc-bridges.tsv), for example one that
 * fills its modifiers in when first asked. {@code PotionUtils.addPotionTooltip} listed what it answered; 1.21.1 asks {@code createModifiers} instead.
 */
public interface LegacyEffectModifierMap {
    Map<Attribute, AttributeModifier> getAttributeModifiers();

    /** 1.21.1's {@code createModifiers}: each modifier of the effect's own map, with the amount 1.20.1's tooltip gave it at that level. */
    static void create(MobEffect effect, int amplifier, BiConsumer<Holder<Attribute>, AttributeModifier> output) {
        ((LegacyEffectModifierMap) effect).getAttributeModifiers().forEach((attribute, modifier) -> {
            double amount = effect instanceof LegacyEffectModifierValue own ? own.getAttributeModifierValue(amplifier, modifier)
                    : RoundCompat.getAttributeModifierValue(effect, amplifier, modifier);
            output.accept(HolderCompat.holder(attribute), new AttributeModifier(modifier.id(), amount, modifier.operation()));
        });
    }
}
