package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.world.food.FoodProperties;

/** Implemented by a mod item class that overrides 1.20.1's {@code Item.getFoodProperties()} ({@link OverrideBridges1201#foodProperties}). */
public interface LegacyFoodSource {
    FoodProperties getFoodProperties();
}
