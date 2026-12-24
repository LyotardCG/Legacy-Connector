package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.world.item.ItemStack;

/** Implemented by a mod class that overrides 1.20.1's {@code DispenserBlockEntity.addItem(ItemStack)} ({@link OverrideBridges1201#insertItem}). */
public interface LegacyDispenserAdd {
    int addItem(ItemStack stack);
}
