package org.kylebeep.legacyconnector.v1_20_1.migrate;

import net.minecraft.world.item.ItemStack;

/** The armour 1.20.1's {@code LivingEntity.getDamageAfterMagicAbsorb} asked, after the hooks of mods ({@code MagicAbsorbArmorLegacy1201Mixin}). */
public interface LegacyArmorAsked {
    Iterable<ItemStack> lc$legacyArmorSlots();
}
