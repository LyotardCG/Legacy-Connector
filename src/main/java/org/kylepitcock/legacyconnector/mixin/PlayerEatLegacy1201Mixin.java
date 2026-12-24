package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyFood1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** {@code Player.eat} feeds the food data through the put-back 1.20.1 method that has the item, the stack and the eater ({@link LegacyFood1201}). */
@Mixin(Player.class)
public abstract class PlayerEatLegacy1201Mixin {
    @WrapOperation(method = "eat(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/food/FoodProperties;)Lnet/minecraft/world/item/ItemStack;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/food/FoodData;eat(Lnet/minecraft/world/food/FoodProperties;)V"), require = 0)
    private void legacyconnector$eatThroughPutBack(FoodData data, FoodProperties properties, Operation<Void> original, @Local(argsOnly = true) ItemStack food) {
        LegacyFood1201.eat(data, properties, food, (Player) (Object) this);
    }
}
