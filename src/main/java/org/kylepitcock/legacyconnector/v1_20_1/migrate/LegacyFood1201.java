package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * 1.20.1 Forge's {@code FoodData.eat(Item, ItemStack, LivingEntity)}: what a player's eating called, with the item, the stack and the eater (1.21.1 has
 * {@code FoodData.eat(FoodProperties)} only, so a mod's injection into the old method had no target). The layer puts the method back
 * ({@code FoodDataEatLegacy1201Mixin}, an {@code E} row, applied before the mods' mixins) and {@code Player.eat} asks it at the point where it
 * used to ({@code PlayerEatLegacy1201Mixin}). This is the recipe for "a removed method whose old arguments exist at the 1.21.1 call site": put the method
 * back, redirect the call site to it, and let the put-back do what the new method does.
 */
public final class LegacyFood1201 {
    private LegacyFood1201() {
    }

    /** The put-back method, implemented on {@code FoodData} by the layer's mixin. */
    public interface Eats {
        void eat(Item item, ItemStack stack, LivingEntity entity);
    }

    private static final ThreadLocal<FoodProperties> PENDING = new ThreadLocal<>();

    /** The food properties the player's {@code eat} was given (the put-back eats exactly these, not the stack's again); null outside such a call. */
    public static FoodProperties pending() {
        return PENDING.get();
    }

    /** {@code Player.eat}'s call of {@code foodData.eat(properties)}: through the put-back, which eats {@code properties}. */
    public static void eat(FoodData data, FoodProperties properties, ItemStack stack, LivingEntity entity) {
        if (!org.kylepitcock.legacyconnector.v1_20_1.Forge1201Runtime.active() || !(data instanceof Eats eats) || stack == null) {
            data.eat(properties);
            return;
        }
        FoodProperties before = PENDING.get();
        PENDING.set(properties);
        try {
            eats.eat(stack.getItem(), stack, entity);
        } finally {
            if (before == null) PENDING.remove();
            else PENDING.set(before);
        }
    }

    /** The put-back's body: eats the pending properties, else the stack's own for this eater. */
    public static void eatBody(FoodData data, ItemStack stack, LivingEntity entity) {
        FoodProperties properties = pending();
        if (properties == null && stack != null) properties = stack.getFoodProperties(entity);
        if (properties != null) data.eat(properties);
    }
}
