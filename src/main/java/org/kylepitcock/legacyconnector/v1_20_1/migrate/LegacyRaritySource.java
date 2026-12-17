package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

/** Implemented by a mod item class that overrides 1.20.1's {@code Item.getRarity(ItemStack)} (1.21.1 keeps the rarity in a data component). */
public interface LegacyRaritySource {
    Rarity getRarity(ItemStack stack);
}
