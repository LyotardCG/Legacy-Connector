package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyFood1201;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Forge 1.20.1's {@code FoodData.eat(Item, ItemStack, LivingEntity)}, put back ({@code E} row of {@code forward/1.20.1/mixin-targets.tsv}) so a mod's
 * injection into it has a target; {@code Player.eat} calls it ({@link PlayerEatLegacy1201Mixin}). Applied before the mods' mixins (priority 100).
 */
@Mixin(value = FoodData.class, priority = 100)
public abstract class FoodDataEatLegacy1201Mixin implements LegacyFood1201.Eats {
    @Override
    public void eat(Item item, ItemStack stack, LivingEntity entity) {
        LegacyFood1201.eatBody((FoodData) (Object) this, stack, entity);
    }
}
