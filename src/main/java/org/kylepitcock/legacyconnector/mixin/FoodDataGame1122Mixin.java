package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.world.food.FoodData;
import net.minecraft.world.food.FoodProperties;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.CoremodSitesGame1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Coremod hook site (generic, {@code CoremodSitesGame1122.FOOD_ADDITION}): 1.12.2 coremods could cancel food points added to a player
 * ({@code FoodStats.addStats(int, float)}, first thing). The 1.21 additions are both {@code FoodData.eat} methods. A no-op without such hooks.
 */
@CoremodHook
@Mixin(FoodData.class)
public abstract class FoodDataGame1122Mixin {
    @Inject(method = "eat(IF)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$coremodFoodAddition(int food, float saturationModifier, CallbackInfo ci) {
        if (CoremodSitesGame1122.FOOD_ADDITION.listed() && CoremodSitesGame1122.foodAdditionCancelled((FoodData) (Object) this, food, saturationModifier)) ci.cancel();
    }

    @Inject(method = "eat(Lnet/minecraft/world/food/FoodProperties;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$coremodFoodPropertiesAddition(FoodProperties properties, CallbackInfo ci) {
        if (!CoremodSitesGame1122.FOOD_ADDITION.listed() || properties == null) return;
        int food = properties.nutrition();
        float modifier = food > 0 ? properties.saturation() / (2.0F * food) : 0.0F;
        if (CoremodSitesGame1122.foodAdditionCancelled((FoodData) (Object) this, food, modifier)) ci.cancel();
    }
}
