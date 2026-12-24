package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.util.List;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;

/**
 * Implemented by a mod's thrown potion that overrides 1.20.1's {@code ThrownPotion.applySplash(List, Entity)} (forward/1.20.1/mc-bridges.tsv): which
 * entities a splash reaches and how. 1.21.1's splash is a private {@code applySplash(Iterable, Entity)}; ThrownPotionLegacySplash1201Mixin calls the
 * override in its place.
 */
public interface LegacyPotionSplash {
    void applySplash(List<MobEffectInstance> effects, Entity hit);
}
