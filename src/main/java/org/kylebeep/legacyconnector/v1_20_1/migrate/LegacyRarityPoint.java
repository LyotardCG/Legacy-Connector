package org.kylebeep.legacyconnector.v1_20_1.migrate;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

/** {@code Item.getRarity(ItemStack)} as it was before 1.20.5, put back on every item under a name of the layer: the place legacy mixins hook. */
public interface LegacyRarityPoint {
    Rarity lc$getRarity(ItemStack stack);
}
