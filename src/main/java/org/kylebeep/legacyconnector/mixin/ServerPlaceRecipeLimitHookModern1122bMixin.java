package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.recipebook.ServerPlaceRecipe;
import org.kylebeep.legacyconnector.mixinplugin.CoremodHook;
import org.kylebeep.legacyconnector.v1_12_2.bridge.CoremodSitesModern1122b;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Coremod hook site (generic, {@code CoremodSitesModern1122b.RECIPE_STACK_LIMIT}): 1.12.2 coremods answer the most items the recipe book puts in a grid
 * slot ({@code ServerRecipeBookHelper}'s 64, still both 64 constants of 1.20.1's {@code ServerPlaceRecipe.getStackSize}). A no-op without such a hook.
 */
@CoremodHook
@Mixin(ServerPlaceRecipe.class)
public abstract class ServerPlaceRecipeLimitHookModern1122bMixin {
    @ModifyExpressionValue(method = "getStackSize", at = @At(value = "CONSTANT", args = "intValue=64"), require = 0)
    private int legacyconnector$coremodModernRecipeStackLimit(int value) {
        return CoremodSitesModern1122b.RECIPE_STACK_LIMIT.listed() ? CoremodSitesModern1122b.recipeStackLimit(value) : value;
    }
}
