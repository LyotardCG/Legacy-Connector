package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Query methods 1.21.1 removed from {@code EnchantmentHelper} (enchantments became data), put back so that 1.20.1 mods' injections into them still have a
 * target ({@code E} rows of {@code forward/1.20.1/mixin-targets.tsv}). Applied before mods' mixins (priority), each answers what vanilla 1.21.1 itself adds
 * nothing to (real enchantments act through their data components); the layer asks them where 1.20.1 did ({@code LegacyQueries1201}).
 */
@Mixin(value = EnchantmentHelper.class, priority = 100)
public abstract class LegacyQueryMethodsMixin {
    /** 1.20.1's {@code EnchantmentHelper.getFireAspect(LivingEntity)}: seconds on fire / 4 a melee hit adds, beyond the enchantments themselves. */
    private static int getFireAspect(LivingEntity entity) {
        return 0;
    }
}
