package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * 1.20.1's {@code HealthBoostMobEffect} (health boost), removed in 1.21 where the effect is a plain {@link MobEffect}: a mod class extending it keeps
 * its {@code (category, color)} constructor and gets the generic effect behaviour (attribute modifiers added with {@code addAttributeModifier}).
 */
public class LegacyHealthBoostMobEffect extends MobEffect {
    public LegacyHealthBoostMobEffect(MobEffectCategory category, int color) {
        super(category, color);
    }
}
