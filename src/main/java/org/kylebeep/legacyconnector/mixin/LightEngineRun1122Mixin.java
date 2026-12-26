package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.level.lighting.LevelLightEngine;
import org.kylebeep.legacyconnector.v1_12_2.client.LightSets1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The end of a run of the light engine: its new light can be read now, so 1.12.2 world listeners are told ({@link LightSets1122}). */
@Mixin(LevelLightEngine.class)
public abstract class LightEngineRun1122Mixin {
    @Inject(method = "runLightUpdates()I", at = @At("RETURN"))
    private void legacyconnector$lightSet1122(CallbackInfoReturnable<Integer> cir) {
        if (LightSets1122.listening) LightSets1122.finished((LevelLightEngine) (Object) this);
    }
}
