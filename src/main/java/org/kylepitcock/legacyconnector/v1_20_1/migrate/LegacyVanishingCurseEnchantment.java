package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.world.entity.EquipmentSlot;

/**
 * 1.20.1's {@code VanishingCurseEnchantment} (curse of vanishing) over {@link LegacyEnchantment}: the costs, maximum level and rules of the original, for mods that extend or
 * create it; the effect of the vanilla enchantment itself is the data-driven 1.21.1 one. Generated with the other removed vanilla enchantment classes.
 */
public class LegacyVanishingCurseEnchantment extends LegacyEnchantment {
    public LegacyVanishingCurseEnchantment(Rarity rarity, EquipmentSlot... slots) {
        super(rarity, LegacyEnchantmentCategory.VANISHABLE, slots);
    }

    @Override
    public int getMinCost(int level) {
        return 25;
    }

    @Override
    public int getMaxCost(int level) {
        return 50;
    }

    @Override
    public int getMaxLevel() {
        return 1;
    }

    @Override
    public boolean isTreasureOnly() {
        return true;
    }

    @Override
    public boolean isCurse() {
        return true;
    }
}
