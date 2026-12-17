package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Farmer's Delight 1.20.1 to 1.21.1 (the library is bridged: its 1.21.1 build is loaded, wiki Bridges). Stand-ins for the classes the 1.21.1 build dropped
 * ({@code lib-classes.tsv}).
 */
public final class FarmersDelightCompat {
    private FarmersDelightCompat() {}

    /** {@code KelpRollItem}: a food that takes twice as long to eat (64 ticks); 1.21.1's kelp roll is a plain item with a food component. */
    public static class KelpRollItem extends Item {
        public KelpRollItem(Item.Properties properties) {
            super(properties);
        }

        @Override
        public int getUseDuration(ItemStack stack, LivingEntity entity) {
            return 64;
        }
    }
}
