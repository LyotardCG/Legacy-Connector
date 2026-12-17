package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.world.food.FoodData;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSitesWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Coremod hook site (generic, {@code CoremodSitesWorld.EXHAUSTION}): 1.7.10 coremods changed the exhaustion FoodStats.addExhaustion adds (a
 * factor: hunger that drains slower). A no-op without such hooks.
 */
@CoremodHook
@Mixin(FoodData.class)
public abstract class FoodDataExhaustionHookMixin {
    @ModifyVariable(method = "addExhaustion", at = @At("HEAD"), argsOnly = true, require = 0)
    private float legacyconnector$coremodExhaustion(float exhaustion) {
        return CoremodSitesWorld.EXHAUSTION.listed() ? CoremodSitesWorld.exhaustion(exhaustion) : exhaustion;
    }
}
