package org.kylebeep.legacyconnector.v1_20_1.migrate;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** 1.20.1's {@code EnchantedGoldenAppleItem}, an item that always glints; 1.20.5 made the glint a data component of a plain item. */
public class LegacyEnchantedGoldenAppleItem extends Item {
    public LegacyEnchantedGoldenAppleItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }
}
