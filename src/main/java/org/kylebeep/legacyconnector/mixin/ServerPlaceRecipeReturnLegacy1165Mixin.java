package org.kylebeep.legacyconnector.mixin;

import net.minecraft.recipebook.ServerPlaceRecipe;
import org.kylebeep.legacyconnector.v1_16_5.migrate.LegacyGridReturn1165;
import org.kylebeep.legacyconnector.v1_16_5.migrate.RecipePlacement1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 1.21.1's {@code clearGrid} moves the items itself; a 1.16 placer that has its own way to take a slot's items is asked for each slot, as in 1.16.5. */
@Mixin(ServerPlaceRecipe.class)
public abstract class ServerPlaceRecipeReturnLegacy1165Mixin {
    @Inject(method = "clearGrid", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$ownReturn(CallbackInfo ci) {
        if (!(this instanceof LegacyGridReturn1165 own)) return;
        RecipePlacement1165.clearGrid(((ServerPlaceRecipe<?, ?>) (Object) this).menu, own);
        ci.cancel();
    }
}
