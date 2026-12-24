package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import org.kylepitcock.legacyconnector.v1_16_5.client.ScreenFields1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 1.16 {@code DisplayEffectsScreen.doRenderEffects = false}: a screen that wrote it (to keep the inventory centred without the effect column) draws no
 * effects; 1.21.1 asks {@code canSeeEffects()} before drawing them. Screens that never wrote the field are untouched.
 */
@Mixin(EffectRenderingInventoryScreen.class)
public abstract class EffectScreenHidden1165Mixin {
    @Inject(method = "canSeeEffects", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$effectsHidden(CallbackInfoReturnable<Boolean> cir) {
        if (ScreenFields1165.effectsHidden(this)) cir.setReturnValue(false);
    }
}
