package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyArmorAsked;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * The armour 1.20.1 asked for its protection enchantments ({@code getArmorSlots} in {@code getDamageAfterMagicAbsorb}), where mods add worn items. The low
 * priority lets any mod's hook into the method; {@link MagicAbsorbHookedArmorLegacy1201Mixin} asks it.
 */
@Mixin(value = LivingEntity.class, priority = 100)
public abstract class MagicAbsorbArmorLegacy1201Mixin implements LegacyArmorAsked {
    @Shadow public abstract Iterable<ItemStack> getArmorSlots();

    @Override
    public Iterable<ItemStack> lc$legacyArmorSlots() {
        return this.getArmorSlots();
    }
}
