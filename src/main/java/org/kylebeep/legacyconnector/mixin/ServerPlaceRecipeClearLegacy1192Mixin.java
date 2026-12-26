package org.kylebeep.legacyconnector.mixin;

import net.minecraft.recipebook.ServerPlaceRecipe;
import org.kylebeep.legacyconnector.v1_19_2.migrate.LegacyGridClear;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Remembers which of its two calls {@code clearGrid()} comes from, for overrides of the old {@code clearGrid(boolean)}; it changes nothing else. */
@Mixin(ServerPlaceRecipe.class)
public abstract class ServerPlaceRecipeClearLegacy1192Mixin implements LegacyGridClear {
    @Unique
    private boolean legacyconnector$ghost;

    @Inject(method = "recipeClicked", at = @At("HEAD"))
    private void legacyconnector$newClick(CallbackInfo ci) {
        legacyconnector$ghost = false;
    }

    @Inject(method = "recipeClicked", at = @At(value = "INVOKE", target = "Lnet/minecraft/recipebook/ServerPlaceRecipe;clearGrid()V"))
    private void legacyconnector$onlyGhost(CallbackInfo ci) {
        legacyconnector$ghost = true;
    }

    @Override
    public boolean legacyconnector$clearedForGhost() {
        return legacyconnector$ghost;
    }
}
