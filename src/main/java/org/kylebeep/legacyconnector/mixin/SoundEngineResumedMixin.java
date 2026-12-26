package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.sounds.SoundEngine;
import org.kylebeep.legacyconnector.v1_12_2.client.LegacySounds1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The game resumes its sounds itself when a pausing screen closes: what a mod paused before plays again too. */
@Mixin(SoundEngine.class)
public abstract class SoundEngineResumedMixin {
    @Inject(method = "resume", at = @At("HEAD"), require = 0)
    private void legacyconnector$resumed(CallbackInfo ci) {
        LegacySounds1122.paused = false;
    }
}
